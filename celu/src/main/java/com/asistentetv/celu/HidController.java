package com.asistentetv.celu;

import android.annotation.SuppressLint;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothHidDevice;
import android.bluetooth.BluetoothHidDeviceAppSdpSettings;
import android.bluetooth.BluetoothManager;
import android.bluetooth.BluetoothProfile;
import android.content.Context;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.Looper;
import android.os.SystemClock;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/** Presenta el celular como mouse + teclado + control multimedia Bluetooth. */
@SuppressLint("MissingPermission") // La actividad pide los permisos antes de usar esta clase
class HidController {

    private static final long RETRY_MS = 8000;
    private static HidController instance;

    static synchronized HidController get(Context c) {
        if (instance == null) instance = new HidController(c.getApplicationContext());
        return instance;
    }

    interface Listener {
        void onStatus(String text, boolean connected);
    }

    static final int ID_MOUSE = 1;
    static final int ID_KEYBOARD = 2;
    static final int ID_CONSUMER = 3;

    static final int BUTTON_LEFT = 1;
    static final int BUTTON_RIGHT = 2;

    private static final byte[] DESCRIPTOR = bytes(
            // Mouse: 3 botones, X, Y, rueda y desplazamiento horizontal
            0x05, 0x01, 0x09, 0x02, 0xA1, 0x01, 0x85, ID_MOUSE, 0x09, 0x01, 0xA1, 0x00,
            0x05, 0x09, 0x19, 0x01, 0x29, 0x03, 0x15, 0x00, 0x25, 0x01, 0x95, 0x03, 0x75, 0x01, 0x81, 0x02,
            0x95, 0x01, 0x75, 0x05, 0x81, 0x03,
            0x05, 0x01, 0x09, 0x30, 0x09, 0x31, 0x09, 0x38, 0x15, 0x81, 0x25, 0x7F, 0x75, 0x08, 0x95, 0x03, 0x81, 0x06,
            0x05, 0x0C, 0x0A, 0x38, 0x02, 0x15, 0x81, 0x25, 0x7F, 0x75, 0x08, 0x95, 0x01, 0x81, 0x06,
            0xC0, 0xC0,
            // Teclado: modificadores, reservado y 6 teclas
            0x05, 0x01, 0x09, 0x06, 0xA1, 0x01, 0x85, ID_KEYBOARD,
            0x05, 0x07, 0x19, 0xE0, 0x29, 0xE7, 0x15, 0x00, 0x25, 0x01, 0x75, 0x01, 0x95, 0x08, 0x81, 0x02,
            0x95, 0x01, 0x75, 0x08, 0x81, 0x03,
            0x95, 0x06, 0x75, 0x08, 0x15, 0x00, 0x25, 0x65, 0x05, 0x07, 0x19, 0x00, 0x29, 0x65, 0x81, 0x00,
            0xC0,
            // Control multimedia: un codigo de 16 bits
            0x05, 0x0C, 0x09, 0x01, 0xA1, 0x01, 0x85, ID_CONSUMER,
            0x15, 0x00, 0x26, 0xFF, 0x03, 0x19, 0x00, 0x2A, 0xFF, 0x03, 0x75, 0x10, 0x95, 0x01, 0x81, 0x00,
            0xC0);

    private final Context context;
    private final Prefs prefs;
    private final List<Listener> listeners = new CopyOnWriteArrayList<>();
    private final Handler main = new Handler(Looper.getMainLooper());
    private String lastText = "Sin conexi\u00F3n";
    private long registeringSince;
    private long pausedUntil; // sin reintentos mientras se vincula otra TV
    private final BluetoothAdapter adapter;
    private final Handler sender;
    private final HandlerThread thread = new HandlerThread("hid");

    private BluetoothHidDevice hid;
    private volatile BluetoothDevice connected;
    private BluetoothDevice pending;
    private boolean requestingProxy;
    private boolean registered;
    private boolean registering;
    private int buttons; // solo se usa en el hilo "sender"

    private HidController(Context context) {
        this.context = context;
        this.prefs = new Prefs(context);
        BluetoothManager m = (BluetoothManager) context.getSystemService(Context.BLUETOOTH_SERVICE);
        adapter = m == null ? null : m.getAdapter();
        thread.start();
        sender = new Handler(thread.getLooper());
    }

    void addListener(Listener l) {
        listeners.add(l);
        l.onStatus(lastText, connected != null);
    }

    void removeListener(Listener l) { listeners.remove(l); }

    String statusText() { return lastText; }

    /** Mientras el usuario quiera estar conectado, reintenta solo cada pocos segundos. */
    private final Runnable retry = new Runnable() {
        @Override public void run() {
            if (!prefs.wanted()) return;
            if (adapter != null && !adapter.isEnabled()) {
                reset();
                status("Bluetooth apagado", false);
            } else if (connected == null) {
                // Si el registro quedo colgado, se descarta y se vuelve a pedir
                if (registering && SystemClock.elapsedRealtime() - registeringSince > RETRY_MS) {
                    hid.unregisterApp();
                    registering = false;
                }
                start();
                reconnect();
            }
            main.postDelayed(this, RETRY_MS);
        }
    };

    /** Activa el reintento automatico. */
    void keepAlive() {
        main.removeCallbacks(retry);
        main.postDelayed(retry, RETRY_MS);
    }

    private void reconnect() {
        String last = prefs.lastDevice();
        if (hid == null || !registered || connected != null || last == null) return;
        if (SystemClock.elapsedRealtime() < pausedUntil) return;
        BluetoothDevice device = adapter.getRemoteDevice(last);
        if (hid.getConnectionState(device) == BluetoothProfile.STATE_DISCONNECTED) hid.connect(device);
    }

    /** El usuario quiere conectarse (tambien al vincular una TV nueva). */
    void want() {
        prefs.wanted(true);
        keepAlive();
    }

    /** Suelta la TV actual para que la nueva pueda conectarse. */
    void prepareForPairing() {
        want();
        pausedUntil = SystemClock.elapsedRealtime() + 180_000;
        pending = null;
        if (hid != null && connected != null) hid.disconnect(connected);
        start();
    }

    private void reset() {
        if (hid != null) adapter.closeProfileProxy(BluetoothProfile.HID_DEVICE, hid);
        hid = null;
        connected = null;
        registered = false;
        registering = false;
        requestingProxy = false;
    }

    BluetoothAdapter adapter() { return adapter; }

    boolean isConnected() { return connected != null; }

    /** Se puede llamar muchas veces: solo hace lo que falte. */
    void start() {
        if (adapter == null || !adapter.isEnabled()) {
            status("Bluetooth apagado", false);
            return;
        }
        if (hid != null) {
            register();
            return;
        }
        if (requestingProxy) return;
        requestingProxy = adapter.getProfileProxy(context, new BluetoothProfile.ServiceListener() {
            @Override public void onServiceConnected(int profile, BluetoothProfile proxy) {
                hid = (BluetoothHidDevice) proxy;
                register();
            }

            @Override public void onServiceDisconnected(int profile) {
                hid = null;
                connected = null;
                registered = false;
                registering = false;
                requestingProxy = false;
                status("Sin conexión", false);
            }
        }, BluetoothProfile.HID_DEVICE);
        if (!requestingProxy) status("Este celular no permite usarse como mouse Bluetooth", false);
    }

    private void register() {
        if (registered || registering) return;
        BluetoothHidDeviceAppSdpSettings sdp = new BluetoothHidDeviceAppSdpSettings(
                "Asistente TV", "Mouse y teclado", "Asistente TV",
                BluetoothHidDevice.SUBCLASS1_COMBO, DESCRIPTOR);
        registeringSince = SystemClock.elapsedRealtime();
        registering = hid.registerApp(sdp, null, null, context.getMainExecutor(), callback);
        if (!registering) status("No se pudo activar el control. Cierra y abre la app", false);
    }

    private final BluetoothHidDevice.Callback callback = new BluetoothHidDevice.Callback() {
        @Override public void onAppStatusChanged(BluetoothDevice plugged, boolean isRegistered) {
            registered = isRegistered;
            registering = false;
            if (!isRegistered) {
                connected = null;
                status("Sin conexión", false);
                return;
            }
            status("Sin conexión", false);
            if (pending != null) {
                connect(pending);
            } else if (prefs.wanted()) {
                reconnect();
            }
        }

        @Override public void onConnectionStateChanged(BluetoothDevice device, int state) {
            if (state == BluetoothProfile.STATE_CONNECTED) {
                if (!prefs.wanted()) {
                    hid.disconnect(device); // el usuario eligio estar desconectado
                    return;
                }
                connected = device;
                pending = null;
                pausedUntil = 0;
                prefs.lastDevice(device.getAddress());
                status("● " + name(device), true);
            } else if (state == BluetoothProfile.STATE_CONNECTING) {
                status("Conectando a " + name(device) + "…", false);
            } else if (state == BluetoothProfile.STATE_DISCONNECTED) {
                if (device.equals(connected)) connected = null;
                if (connected == null) status(prefs.wanted() ? "Buscando la TV\u2026" : "Desconectado", false);
                if (pending != null && !pending.equals(device)) connect(pending);
            }
        }

        @Override public void onGetReport(BluetoothDevice device, byte type, byte id, int bufferSize) {
            int size = id == ID_MOUSE ? 5 : id == ID_KEYBOARD ? 8 : 2;
            if (hid != null) hid.replyReport(device, type, id, new byte[size]);
        }

        @Override public void onSetReport(BluetoothDevice device, byte type, byte id, byte[] data) {
            if (hid != null) hid.reportError(device, BluetoothHidDevice.ERROR_RSP_SUCCESS);
        }
    };

    void connect(BluetoothDevice device) {
        want();
        pausedUntil = 0;
        prefs.lastDevice(device.getAddress());
        pending = device;
        if (hid == null || !registered) {
            start();
            return;
        }
        if (connected != null) {
            if (connected.equals(device)) {
                pending = null;
                return;
            }
            hid.disconnect(connected); // al desconectarse se conecta la pendiente
            return;
        }
        status("Conectando a " + name(device) + "…", false);
        pending = null;
        if (!hid.connect(device)) status("No se pudo conectar. Revisa que la TV esté encendida", false);
    }

    void disconnect() {
        prefs.wanted(false);
        main.removeCallbacks(retry);
        pending = null;
        if (hid != null && connected != null) hid.disconnect(connected);
        status("Desconectado", false);
    }

    static String name(BluetoothDevice d) {
        String n = d.getName();
        return n == null ? d.getAddress() : n;
    }

    private void status(String text, boolean isConnected) {
        lastText = text;
        for (Listener l : listeners) l.onStatus(text, isConnected);
    }

    // ---- Envio de datos ----

    void move(int dx, int dy) {
        sender.post(() -> {
            int x = dx, y = dy;
            while (x != 0 || y != 0) {
                int sx = clamp(x), sy = clamp(y);
                mouse(sx, sy, 0, 0);
                x -= sx;
                y -= sy;
            }
        });
    }

    void scroll(int wheel, int pan) {
        sender.post(() -> mouse(0, 0, clamp(wheel), clamp(pan)));
    }

    void button(int mask, boolean down) {
        sender.post(() -> {
            buttons = down ? buttons | mask : buttons & ~mask;
            mouse(0, 0, 0, 0);
        });
    }

    void click(int mask) {
        sender.post(() -> {
            buttons |= mask;
            mouse(0, 0, 0, 0);
            SystemClock.sleep(20);
            buttons &= ~mask;
            mouse(0, 0, 0, 0);
        });
    }

    void key(int usage, boolean down) {
        sender.post(() -> keyboard(0, down ? usage : 0));
    }

    void tapKey(int modifier, int usage) {
        sender.post(() -> {
            keyboard(modifier, usage);
            SystemClock.sleep(8);
            keyboard(0, 0);
            SystemClock.sleep(8);
        });
    }

    /** Varias teclas seguidas (por ejemplo los digitos de un canal). */
    void tapKeys(int[] usages, long gapMs) {
        sender.post(() -> {
            for (int u : usages) {
                keyboard(0, u);
                SystemClock.sleep(30);
                keyboard(0, 0);
                SystemClock.sleep(gapMs);
            }
        });
    }

    /** Un boton multimedia repetido varias veces. */
    void tapConsumer(int usage, int times, long gapMs) {
        sender.post(() -> {
            for (int i = 0; i < times; i++) {
                send(ID_CONSUMER, bytes(usage & 0xFF, usage >> 8));
                SystemClock.sleep(30);
                send(ID_CONSUMER, bytes(0, 0));
                SystemClock.sleep(gapMs);
            }
        });
    }

    void consumer(int usage, boolean down) {
        int v = down ? usage : 0;
        sender.post(() -> send(ID_CONSUMER, bytes(v & 0xFF, v >> 8)));
    }

    private void mouse(int dx, int dy, int wheel, int pan) {
        send(ID_MOUSE, bytes(buttons, dx, dy, wheel, pan));
    }

    private void keyboard(int modifier, int usage) {
        send(ID_KEYBOARD, bytes(modifier, 0, usage, 0, 0, 0, 0, 0));
    }

    private void send(int id, byte[] data) {
        BluetoothHidDevice h = hid;
        BluetoothDevice d = connected;
        if (h != null && d != null) h.sendReport(d, id, data);
    }

    private static int clamp(int v) { return Math.max(-127, Math.min(127, v)); }

    private static byte[] bytes(int... values) {
        byte[] out = new byte[values.length];
        for (int i = 0; i < values.length; i++) out[i] = (byte) values[i];
        return out;
    }
}
