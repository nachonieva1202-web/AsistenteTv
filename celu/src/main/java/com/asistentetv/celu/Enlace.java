package com.asistentetv.celu;

import android.content.Context;
import android.net.DhcpInfo;
import android.net.wifi.WifiManager;
import android.os.Handler;
import android.os.Looper;

import com.asistentetv.nucleo.Protocolo;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.net.SocketTimeoutException;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Conexion por WiFi con la app de la tele: busca la tele en la red, se conecta, se empareja con un
 * codigo y reconecta sola si se corta. Los mensajes llegan en el hilo principal.
 */
class Enlace {

    interface Oyente {
        void estado(String texto, boolean conectado);
        void mensaje(String[] campos);
    }

    private final Context contexto;
    private final Prefs prefs;
    private final Oyente oyente;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final ExecutorService escritor = Executors.newSingleThreadExecutor();

    private volatile boolean activo;
    private volatile Socket socket;
    private volatile OutputStream salida;
    private volatile boolean conectado;
    private Thread hilo;
    private String ultimoEstado = "Buscando la tele\u2026";

    Enlace(Context c, Prefs p, Oyente o) {
        contexto = c.getApplicationContext();
        prefs = p;
        oyente = o;
    }

    boolean conectado() { return conectado; }

    String estado() { return ultimoEstado; }

    synchronized void iniciar() {
        if (activo) return;
        activo = true;
        hilo = new Thread(new Runnable() {
            @Override public void run() { bucle(); }
        }, "enlace");
        hilo.setDaemon(true);
        hilo.start();
    }

    synchronized void detener() {
        activo = false;
        cerrarSocket();
        if (hilo != null) hilo.interrupt();
        hilo = null;
    }

    /** Vuelve a buscar la tele desde cero (por ejemplo si cambio de IP). */
    void olvidarTele() {
        prefs.hostTele("");
        prefs.tokenTele("");
        prefs.nombreTele("");
        cerrarSocket();
    }

    /** Fija la IP a mano cuando la busqueda automatica no la encuentra. */
    void usarIp(String ip) {
        prefs.hostTele(ip == null ? "" : ip.trim());
        cerrarSocket();
    }

    void enviar(final String linea) {
        final OutputStream o = salida;
        if (o == null) return;
        escritor.execute(new Runnable() {
            @Override public void run() {
                try {
                    o.write((linea + "\n").getBytes(StandardCharsets.UTF_8));
                    o.flush();
                } catch (Exception e) {
                    cerrarSocket();
                }
            }
        });
    }

    private void cerrarSocket() {
        conectado = false;
        salida = null;
        Socket s = socket;
        socket = null;
        if (s != null) {
            try { s.close(); } catch (Exception e) { /* nada */ }
        }
    }

    private void estado(final String texto, final boolean ok) {
        ultimoEstado = texto;
        main.post(new Runnable() {
            @Override public void run() { oyente.estado(texto, ok); }
        });
    }

    private void bucle() {
        int fallos = 0;
        while (activo) {
            try {
                String host = prefs.hostTele();
                int puerto = Protocolo.PUERTO_TCP;
                if (host.isEmpty()) {
                    estado("Buscando la tele\u2026", false);
                    String[] r = buscar();
                    if (r == null) {
                        pausa(2500);
                        continue;
                    }
                    host = r[0];
                    puerto = Integer.parseInt(r[1]);
                    prefs.hostTele(host);
                    prefs.nombreTele(r[2]);
                }
                conectar(host, puerto);
                fallos = 0;
            } catch (InterruptedException e) {
                return;
            } catch (Exception e) {
                fallos++;
                // Si la tele cambio de IP, tras varios intentos se vuelve a buscar
                if (fallos >= 4 && !prefs.hostTele().isEmpty()) {
                    prefs.hostTele("");
                    fallos = 0;
                }
            }
            conectado = false;
            salida = null;
            if (activo) {
                estado("Tele sin conexi\u00F3n. Reintentando\u2026", false);
                try { pausa(2000); } catch (InterruptedException e) { return; }
            }
        }
    }

    private void pausa(long ms) throws InterruptedException {
        Thread.sleep(ms);
    }

    private void conectar(String host, int puerto) throws Exception {
        estado("Conectando con la tele\u2026", false);
        Socket s = new Socket();
        s.connect(new InetSocketAddress(host, puerto), 3000);
        s.setTcpNoDelay(true);
        s.setSoTimeout(6000);
        socket = s;
        salida = s.getOutputStream();
        BufferedReader in = new BufferedReader(new InputStreamReader(s.getInputStream(), StandardCharsets.UTF_8));
        enviar(Protocolo.linea(Protocolo.HOLA, prefs.tokenTele(), nombreCelu()));
        long ultimoRx = System.currentTimeMillis();
        try {
            while (activo && socket == s) {
                String linea;
                try {
                    linea = in.readLine();
                } catch (SocketTimeoutException e) {
                    if (System.currentTimeMillis() - ultimoRx > 20000) throw e;
                    enviar(Protocolo.PING);
                    continue;
                }
                if (linea == null) break;
                ultimoRx = System.currentTimeMillis();
                final String[] f = Protocolo.partir(linea);
                if (f.length == 0) continue;
                String tipo = f[0];
                if (Protocolo.PONG.equals(tipo)) continue;
                if (Protocolo.OK.equals(tipo)) {
                    conectado = true;
                    String n = prefs.nombreTele();
                    estado("Tele conectada" + (n.isEmpty() ? "" : " \u00B7 " + n), true);
                } else if (Protocolo.PEDIR_CODIGO.equals(tipo)) {
                    conectado = false;
                    estado("Escrib\u00ED el c\u00F3digo que muestra la tele", false);
                } else if (Protocolo.EMPAREJADO.equals(tipo) && f.length > 1) {
                    prefs.tokenTele(f[1]);
                    conectado = true;
                    String n = prefs.nombreTele();
                    estado("Tele conectada" + (n.isEmpty() ? "" : " \u00B7 " + n), true);
                } else if (Protocolo.CODIGO_MAL.equals(tipo)) {
                    estado("C\u00F3digo incorrecto. Prob\u00E1 de nuevo", false);
                }
                main.post(new Runnable() {
                    @Override public void run() { oyente.mensaje(f); }
                });
            }
        } finally {
            conectado = false;
            salida = null;
            try { s.close(); } catch (Exception e) { /* nada */ }
            if (socket == s) socket = null;
        }
    }

    private String nombreCelu() {
        String m = android.os.Build.MODEL;
        return m == null ? "Celular" : m;
    }

    /** Pregunta por UDP en la red. Devuelve {ip, puerto, nombre} o null. */
    @SuppressWarnings("deprecation")
    private String[] buscar() {
        DatagramSocket ds = null;
        try {
            ds = new DatagramSocket();
            ds.setBroadcast(true);
            ds.setSoTimeout(900);
            byte[] pregunta = Protocolo.BUSCAR_TELE.getBytes(StandardCharsets.UTF_8);
            for (int intento = 0; intento < 3 && activo; intento++) {
                for (InetAddress a : direcciones()) {
                    try {
                        ds.send(new DatagramPacket(pregunta, pregunta.length, a, Protocolo.PUERTO_UDP));
                    } catch (Exception e) { /* se prueba con la siguiente */ }
                }
                byte[] buf = new byte[512];
                DatagramPacket p = new DatagramPacket(buf, buf.length);
                try {
                    ds.receive(p);
                } catch (SocketTimeoutException e) {
                    continue;
                }
                String texto = new String(p.getData(), 0, p.getLength(), StandardCharsets.UTF_8).trim();
                String[] f = Protocolo.partir(texto);
                if (f.length >= 3 && Protocolo.RESPUESTA_TELE.equals(f[0])) {
                    return new String[]{p.getAddress().getHostAddress(), f[2], f[1]};
                }
            }
        } catch (Exception e) {
            return null;
        } finally {
            if (ds != null) ds.close();
        }
        return null;
    }

    @SuppressWarnings("deprecation")
    private java.util.List<InetAddress> direcciones() {
        java.util.List<InetAddress> l = new java.util.ArrayList<InetAddress>();
        try {
            WifiManager w = (WifiManager) contexto.getSystemService(Context.WIFI_SERVICE);
            DhcpInfo d = w == null ? null : w.getDhcpInfo();
            if (d != null && d.ipAddress != 0) {
                int b = (d.ipAddress & d.netmask) | ~d.netmask;
                byte[] q = new byte[]{(byte) (b & 0xFF), (byte) ((b >> 8) & 0xFF),
                        (byte) ((b >> 16) & 0xFF), (byte) ((b >> 24) & 0xFF)};
                l.add(InetAddress.getByAddress(q));
            }
            l.add(InetAddress.getByAddress(new byte[]{(byte) 255, (byte) 255, (byte) 255, (byte) 255}));
        } catch (Exception e) { /* nada */ }
        return l;
    }
}
