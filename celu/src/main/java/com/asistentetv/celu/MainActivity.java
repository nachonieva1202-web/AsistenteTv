package com.asistentetv.celu;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.bluetooth.BluetoothAdapter;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import com.asistentetv.nucleo.Comando;
import com.asistentetv.nucleo.InterpreteEnVivo;

import java.util.ArrayList;
import java.util.List;

/**
 * Pantalla unica de la app del celu. Une la voz, el interprete, la conexion con la tele y las pantallas.
 * Mantener apretado el microfono: habla y las ordenes se ejecutan mientras se las dice.
 */
public class MainActivity extends Activity implements Enlace.Oyente, Ejecutor.Oyente, Voz.Oyente,
        HidController.Listener {

    static final int PANTALLA_PRINCIPAL = 0;
    static final int PANTALLA_TOUCHPAD = 1;
    static final int PANTALLA_AJUSTES = 2;
    static final int PANTALLA_CONEXION = 3;
    static final int PANTALLA_AYUDA = 4;

    private static final int PEDIDO_PERMISOS = 10;
    private static final int PEDIDO_BLUETOOTH = 11;

    Prefs prefs;
    HidController hid;
    Enlace enlace;
    Ejecutor ejecutor;
    private Voz voz;
    private final InterpreteEnVivo interprete = new InterpreteEnVivo();
    private final Handler main = new Handler(Looper.getMainLooper());
    private Vibrator vibrador;

    private FrameLayout raiz;
    private FrameLayout contenido;
    private FrameLayout menu;
    private LinearLayout panel;
    private View velo;
    private boolean menuAbierto;
    private boolean submenuTouchpad;

    private int actual = -1;
    private PantallaPrincipal principal;
    private PantallaConexion conexion;

    private String textoActual = "";
    private int ordenesEnFrase;
    private boolean hayPregunta;
    private boolean pidioEncender;
    private String estadoWifi = "Buscando la tele\u2026";

    @Override protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        prefs = new Prefs(this);
        hid = HidController.get(this);
        enlace = new Enlace(this, prefs, this);
        ejecutor = new Ejecutor(hid, enlace, this);
        voz = new Voz(this, this);
        vibrador = (Vibrator) getSystemService(VIBRATOR_SERVICE);

        getWindow().setStatusBarColor(Tema.FONDO);
        getWindow().setNavigationBarColor(Tema.FONDO);
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR
                | (Build.VERSION.SDK_INT >= 26 ? View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR : 0));

        raiz = new FrameLayout(this);
        raiz.setBackgroundColor(Tema.FONDO);
        contenido = new FrameLayout(this);
        raiz.addView(contenido, new FrameLayout.LayoutParams(Tema.MATCH, Tema.MATCH));
        armarMenu();
        setContentView(raiz);

        ir(PANTALLA_PRINCIPAL);
        pedirPermisos();
        hid.addListener(this);
    }

    @Override protected void onStart() {
        super.onStart();
        enlace.iniciar();
    }

    @Override protected void onResume() {
        super.onResume();
        iniciarBluetooth();
    }

    @Override protected void onPause() {
        voz.terminar();
        super.onPause();
    }

    @Override protected void onStop() {
        enlace.detener();
        super.onStop();
    }

    @Override protected void onDestroy() {
        hid.removeListener(this);
        voz.destruir();
        super.onDestroy();
    }

    @Override public void onBackPressed() {
        if (menuAbierto) {
            cerrarMenu();
        } else if (actual != PANTALLA_PRINCIPAL) {
            ir(PANTALLA_PRINCIPAL);
        } else {
            super.onBackPressed();
        }
    }

    // ------------------------------------------------------------ Permisos y Bluetooth

    private boolean permiso(String p) {
        return checkSelfPermission(p) == PackageManager.PERMISSION_GRANTED;
    }

    boolean permisosBluetooth() {
        if (Build.VERSION.SDK_INT < 31) return true;
        return permiso(Manifest.permission.BLUETOOTH_CONNECT) && permiso(Manifest.permission.BLUETOOTH_ADVERTISE);
    }

    private void pedirPermisos() {
        List<String> falta = new ArrayList<String>();
        if (!permiso(Manifest.permission.RECORD_AUDIO)) falta.add(Manifest.permission.RECORD_AUDIO);
        if (!permisosBluetooth()) {
            falta.add(Manifest.permission.BLUETOOTH_CONNECT);
            falta.add(Manifest.permission.BLUETOOTH_ADVERTISE);
        }
        if (Build.VERSION.SDK_INT >= 33 && !permiso(Manifest.permission.POST_NOTIFICATIONS)) {
            falta.add(Manifest.permission.POST_NOTIFICATIONS);
        }
        if (!falta.isEmpty()) requestPermissions(falta.toArray(new String[0]), PEDIDO_PERMISOS);
    }

    @Override public void onRequestPermissionsResult(int codigo, String[] permisos, int[] resultados) {
        super.onRequestPermissionsResult(codigo, permisos, resultados);
        iniciarBluetooth();
        refrescarEstado();
    }

    private void iniciarBluetooth() {
        if (!permisosBluetooth()) return;
        BluetoothAdapter a = hid.adapter();
        if (a != null && !a.isEnabled() && !pidioEncender) {
            pidioEncender = true;
            startActivityForResult(new Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE), PEDIDO_BLUETOOTH);
            return;
        }
        hid.start();
        if (prefs.wanted() && a != null && a.isEnabled()) HidService.start(this);
    }

    /** Deja la tele lista para vincularse por Bluetooth con este celular. */
    void vincularNueva() {
        if (!permisosBluetooth()) {
            aviso("Falta el permiso de dispositivos cercanos");
            pedirPermisos();
            return;
        }
        new AlertDialog.Builder(this)
                .setTitle("Vincular una tele nueva")
                .setMessage("1. Toc\u00E1 Continuar y dej\u00E1 que el celular sea visible.\n\n"
                        + "2. En la tele and\u00E1 a Ajustes > Controles remotos y accesorios > Vincular accesorio.\n\n"
                        + "3. Eleg\u00ED \u201CAsistente TV\u201D o el nombre de tu celular y acept\u00E1 el c\u00F3digo en los dos.\n\n"
                        + "Dej\u00E1 esta app abierta mientras tanto.")
                .setPositiveButton("Continuar", (d, w) -> {
                    hid.prepareForPairing();
                    HidService.start(this);
                    Intent i = new Intent(BluetoothAdapter.ACTION_REQUEST_DISCOVERABLE);
                    i.putExtra(BluetoothAdapter.EXTRA_DISCOVERABLE_DURATION, 180);
                    startActivity(i);
                })
                .setNegativeButton("Cancelar", null)
                .show();
    }

    // ------------------------------------------------------------ Pantallas y menu

    void ir(int pantalla) {
        if (menuAbierto) cerrarMenu();
        actual = pantalla;
        principal = null;
        conexion = null;
        contenido.removeAllViews();
        View v;
        switch (pantalla) {
            case PANTALLA_TOUCHPAD:
                v = new PantallaTouchpad(this);
                break;
            case PANTALLA_AJUSTES:
                v = new PantallaAjustes(this);
                break;
            case PANTALLA_CONEXION:
                conexion = new PantallaConexion(this);
                v = conexion;
                break;
            case PANTALLA_AYUDA:
                v = new PantallaAyuda(this);
                break;
            default:
                principal = new PantallaPrincipal(this);
                principal.mic.oyente(new VistaMicrofono.Oyente() {
                    @Override public void alApretar() { apretarMicrofono(); }
                    @Override public void alSoltar() { voz.terminar(); }
                });
                v = principal;
                break;
        }
        contenido.addView(v, new FrameLayout.LayoutParams(Tema.MATCH, Tema.MATCH));
        refrescarEstado();
    }

    private void armarMenu() {
        menu = new FrameLayout(this);
        menu.setVisibility(View.GONE);
        velo = new View(this);
        velo.setBackgroundColor(0x66000000);
        velo.setOnClickListener(v -> cerrarMenu());
        menu.addView(velo, new FrameLayout.LayoutParams(Tema.MATCH, Tema.MATCH));

        panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        float r = Tema.dpf(this, 26);
        GradientDrawable fondo = new GradientDrawable();
        fondo.setColor(Tema.TARJETA);
        fondo.setCornerRadii(new float[]{0, 0, r, r, r, r, 0, 0});
        panel.setBackground(fondo);
        panel.setClickable(true);
        menu.addView(panel, new FrameLayout.LayoutParams(Tema.dp(this, 300), Tema.MATCH));
        raiz.addView(menu, new FrameLayout.LayoutParams(Tema.MATCH, Tema.MATCH));
    }

    private void llenarMenu() {
        panel.removeAllViews();
        LinearLayout cabecera = new LinearLayout(this);
        cabecera.setOrientation(LinearLayout.VERTICAL);
        cabecera.setPadding(Tema.dp(this, 22), Tema.dp(this, 36), Tema.dp(this, 22), Tema.dp(this, 18));
        cabecera.addView(Tema.texto(this, "Asistente TV", 24, Tema.PRINCIPAL, true));
        TextView sub = Tema.texto(this, textoEstado(), 12.5f, Tema.conAlfa(Tema.TEXTO, 190), false);
        sub.setPadding(0, Tema.dp(this, 4), 0, 0);
        cabecera.addView(sub);
        panel.addView(cabecera, new LinearLayout.LayoutParams(Tema.MATCH, Tema.WRAP));

        ScrollView scroll = new ScrollView(this);
        LinearLayout lista = new LinearLayout(this);
        lista.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(lista, new ScrollView.LayoutParams(Tema.MATCH, Tema.WRAP));
        panel.addView(scroll, new LinearLayout.LayoutParams(Tema.MATCH, 0, 1));

        lista.addView(Tema.fila(this, "Asistente de voz", null, v -> ir(PANTALLA_PRINCIPAL)));
        lista.addView(Tema.fila(this, "Touchpad  " + (submenuTouchpad ? "\u25BE" : "\u25B8"), null, v -> {
            submenuTouchpad = !submenuTouchpad;
            llenarMenu();
        }));
        if (submenuTouchpad) {
            lista.addView(sub("Modo touchpad", v -> {
                prefs.modoFlechas(false);
                ir(PANTALLA_TOUCHPAD);
            }));
            lista.addView(sub("Flechas y OK", v -> {
                prefs.modoFlechas(true);
                ir(PANTALLA_TOUCHPAD);
            }));
            lista.addView(sub("Sensibilidad", v -> ir(PANTALLA_AJUSTES)));
            lista.addView(sub("Vibraci\u00F3n", v -> ir(PANTALLA_AJUSTES)));
            lista.addView(sub("Botones r\u00E1pidos", v -> ir(PANTALLA_AJUSTES)));
        }
        lista.addView(Tema.fila(this, "Conexi\u00F3n", null, v -> ir(PANTALLA_CONEXION)));
        lista.addView(Tema.fila(this, "C\u00F3mo hablarle", null, v -> ir(PANTALLA_AYUDA)));
    }

    private View sub(String texto, View.OnClickListener al) {
        LinearLayout f = Tema.fila(this, texto, null, al);
        f.setPadding(Tema.dp(this, 40), Tema.dp(this, 8), Tema.dp(this, 18), Tema.dp(this, 8));
        f.setMinimumHeight(Tema.dp(this, 44));
        return f;
    }

    void abrirMenu() {
        if (menuAbierto) return;
        menuAbierto = true;
        llenarMenu();
        menu.setVisibility(View.VISIBLE);
        panel.setTranslationX(-Tema.dp(this, 300));
        velo.setAlpha(0f);
        panel.animate().translationX(0).setDuration(200).start();
        velo.animate().alpha(1f).setDuration(200).start();
    }

    void cerrarMenu() {
        if (!menuAbierto) return;
        menuAbierto = false;
        velo.animate().alpha(0f).setDuration(160).start();
        panel.animate().translationX(-Tema.dp(this, 300)).setDuration(160)
                .withEndAction(() -> menu.setVisibility(View.GONE)).start();
    }

    // ------------------------------------------------------------ Estado

    private String textoEstado() {
        return estadoWifi + "\n" + hid.statusText();
    }

    private void refrescarEstado() {
        if (principal != null) principal.estado(textoEstado());
        if (conexion != null) conexion.estadoWifi(estadoWifi);
    }

    @Override public void aviso(String texto) {
        Toast.makeText(this, texto, Toast.LENGTH_SHORT).show();
    }

    void vibrar(int ms) {
        if (prefs.vibracion() && vibrador != null) {
            vibrador.vibrate(VibrationEffect.createOneShot(ms, VibrationEffect.DEFAULT_AMPLITUDE));
        }
    }

    // ------------------------------------------------------------ Enlace.Oyente (WiFi)

    @Override public void estado(String texto, boolean conectado) {
        estadoWifi = texto;
        refrescarEstado();
    }

    @Override public void mensaje(String[] campos) {
        ejecutor.alMensaje(campos);
    }

    // ------------------------------------------------------------ HidController.Listener (Bluetooth)

    @Override public void onStatus(String text, boolean connected) {
        refrescarEstado();
    }

    // ------------------------------------------------------------ Ejecutor.Oyente

    @Override public void pregunta(String texto) {
        hayPregunta = texto != null;
        interprete.esperarConfirmacion(hayPregunta);
        if (principal != null) {
            if (hayPregunta) {
                main.removeCallbacks(borrarAccion);
                principal.accion("\u00BF" + texto + "? Dec\u00ED s\u00ED o no");
            } else {
                principal.accion(null);
            }
        }
    }

    @Override public void estadoTele() { }

    // ------------------------------------------------------------ Voz

    private void apretarMicrofono() {
        if (!permiso(Manifest.permission.RECORD_AUDIO)) {
            pedirPermisos();
            return;
        }
        if (!Voz.disponible(this)) {
            aviso("Este celular no tiene reconocimiento de voz");
            return;
        }
        voz.empezar();
    }

    private final Runnable borrarAccion = new Runnable() {
        @Override public void run() {
            if (principal != null && !hayPregunta) principal.accion(null);
        }
    };

    private final Runnable estable = new Runnable() {
        @Override public void run() { ejecutar(interprete.alEstabilizarse(textoActual)); }
    };

    private void ejecutar(List<Comando> ordenes) {
        for (Comando c : ordenes) {
            ordenesEnFrase++;
            ejecutor.ejecutar(c);
            if (principal != null && !hayPregunta) {
                principal.accion(c.describir());
                main.removeCallbacks(borrarAccion);
                main.postDelayed(borrarAccion, 2500);
            }
        }
        if (!ordenes.isEmpty()) vibrar(8);
    }

    @Override public void escuchando(boolean si) {
        if (principal != null) {
            principal.mic.activo(si);
            principal.onda.activo(si);
        }
        ejecutor.escuchando(si);
        if (si) {
            interprete.reiniciar();
            interprete.esperarConfirmacion(hayPregunta);
            textoActual = "";
            ordenesEnFrase = 0;
            if (principal != null) {
                principal.frase("");
                if (!hayPregunta) principal.accion(null);
            }
            vibrar(25);
        } else {
            vibrar(15);
        }
    }

    @Override public void nivel(float n) {
        if (principal != null) {
            principal.mic.nivel(n);
            principal.onda.nivel(n);
        }
    }

    @Override public void parcial(String texto) {
        textoActual = texto;
        if (principal != null) principal.frase(texto);
        ejecutor.texto(texto);
        ejecutar(interprete.alParcial(texto));
        main.removeCallbacks(estable);
        main.postDelayed(estable, interprete.retardoEstableMs(texto));
    }

    @Override public void finalizado(String texto) {
        main.removeCallbacks(estable);
        List<Comando> ordenes = interprete.alFinal(texto);
        if (!texto.isEmpty()) {
            textoActual = texto;
            if (principal != null) principal.frase(texto);
            ejecutor.texto(texto);
        }
        ejecutar(ordenes);
        if (!texto.isEmpty() && ordenesEnFrase == 0 && principal != null && !hayPregunta) {
            principal.accion("No entend\u00ED");
            main.removeCallbacks(borrarAccion);
            main.postDelayed(borrarAccion, 2500);
        }
        ordenesEnFrase = 0;
        textoActual = "";
    }

    @Override public void problema(String mensaje) {
        aviso(mensaje);
    }
}
