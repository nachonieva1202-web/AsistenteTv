package com.asistentetv.tele;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.GestureDescription;
import android.content.Intent;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.media.AudioManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.DisplayMetrics;
import android.view.KeyEvent;
import android.view.WindowManager;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;

import com.asistentetv.nucleo.CoincidenciaApps;
import com.asistentetv.nucleo.Comando;
import com.asistentetv.nucleo.Protocolo;
import com.asistentetv.nucleo.Textos;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * El "ojo y la mano" en la tele: lee la pantalla, abre apps, escribe en buscadores, elige elementos
 * por numero y muestra la burbuja. Recibe las ordenes del celular por WiFi y las ejecuta una por una.
 */
public class ServicioAsistente extends AccessibilityService implements Servidor.Oyente {

    private static final int HECHO = 0, ENTER = 1, FALLO = 2;

    private final Handler main = new Handler(Looper.getMainLooper());
    private final ExecutorService trabajo = Executors.newSingleThreadExecutor();
    private Servidor servidor;
    private Capa capa;
    private WindowManager ventanas;

    private volatile String paquete = "";
    private volatile boolean enVivo;
    private volatile boolean numerosVisibles;
    private volatile List<Pantalla.Elemento> numeradas = new ArrayList<Pantalla.Elemento>();
    private volatile Runnable pendiente;

    // ------------------------------------------------------------ Ciclo de vida

    @Override protected void onServiceConnected() {
        super.onServiceConnected();
        try {
            ventanas = (WindowManager) getSystemService(WINDOW_SERVICE);
            capa = new Capa(this);
            WindowManager.LayoutParams lp = new WindowManager.LayoutParams(
                    WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.MATCH_PARENT,
                    WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
                            | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
                            | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                    PixelFormat.TRANSLUCENT);
            ventanas.addView(capa, lp);
        } catch (RuntimeException e) {
            capa = null; // sin burbuja, pero las ordenes siguen funcionando
        }
        servidor = new Servidor(this, this);
        servidor.iniciar();
    }

    @Override public boolean onUnbind(Intent intent) {
        apagar();
        return super.onUnbind(intent);
    }

    @Override public void onDestroy() {
        apagar();
        super.onDestroy();
    }

    private void apagar() {
        if (servidor != null) servidor.detener();
        servidor = null;
        if (capa != null && ventanas != null) {
            try { ventanas.removeView(capa); } catch (RuntimeException e) { /* ya no estaba */ }
        }
        capa = null;
    }

    @Override public void onInterrupt() { }

    // ------------------------------------------------------------ Eventos de pantalla

    @Override public void onAccessibilityEvent(AccessibilityEvent e) {
        CharSequence p = e.getPackageName();
        if (p == null) return;
        final String pkg = p.toString();
        if (pkg.equals(getPackageName())) return;
        int tipo = e.getEventType();
        if (tipo == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
            if (pkg.contains("systemui") || pkg.contains("inputmethod") || pkg.contains("latin")) return;
            if (!pkg.equals(paquete)) {
                paquete = pkg;
                trabajo.execute(new Runnable() {
                    @Override public void run() {
                        enVivo = esEnVivo(pkg);
                        enviarEstado();
                    }
                });
            }
        }
        if (numerosVisibles) programarRefresco();
    }

    private boolean esEnVivo(String pkg) {
        String et = Textos.normalizar(Apps.etiquetaDe(this, pkg));
        return et.contains("en vivo") || et.contains("tv en directo")
                || (et.contains("live") && (et.contains("tv") || et.contains("channel")))
                || pkg.contains("livetv") || pkg.equals("com.google.android.tv") || pkg.equals("com.android.tv");
    }

    private void enviarEstado() {
        if (servidor != null) {
            servidor.enviar(Protocolo.linea(Protocolo.ESTADO, enVivo ? "1" : "0", numerosVisibles ? "1" : "0"));
        }
    }

    private final Runnable refresco = new Runnable() {
        @Override public void run() {
            trabajo.execute(new Runnable() {
                @Override public void run() {
                    if (numerosVisibles) calcularNumeros();
                }
            });
        }
    };

    private void programarRefresco() {
        main.removeCallbacks(refresco);
        main.postDelayed(refresco, 600);
    }

    // ------------------------------------------------------------ Servidor.Oyente (hilos de red)

    @Override public void comando(final Comando c) {
        trabajo.execute(new Runnable() {
            @Override public void run() {
                try {
                    ejecutar(c);
                } catch (RuntimeException e) {
                    error("No pude hacerlo");
                }
            }
        });
    }

    @Override public void escuchando(final boolean si) {
        ui(new Runnable() { @Override public void run() { if (capa != null) capa.escuchando(si); } });
    }

    @Override public void texto(final String t) {
        ui(new Runnable() { @Override public void run() { if (capa != null) capa.frase(t); } });
    }

    @Override public void pedirCodigo(final String codigo) {
        ui(new Runnable() { @Override public void run() { if (capa != null) capa.codigo(codigo); } });
        main.postDelayed(new Runnable() {
            @Override public void run() { if (capa != null) capa.codigo(null); }
        }, 120000);
    }

    @Override public void emparejado() {
        ui(new Runnable() { @Override public void run() { if (capa != null) capa.codigo(null); } });
    }

    @Override public void clienteConectado(final String nombre) {
        ui(new Runnable() {
            @Override public void run() {
                if (capa != null) {
                    capa.codigo(null);
                    capa.accion("Conectado: " + nombre);
                }
            }
        });
        trabajo.execute(new Runnable() {
            @Override public void run() {
                if (paquete.isEmpty()) {
                    AccessibilityNodeInfo raiz = getRootInActiveWindow();
                    if (raiz != null && raiz.getPackageName() != null) {
                        paquete = raiz.getPackageName().toString();
                        enVivo = esEnVivo(paquete);
                    }
                }
                enviarEstado();
            }
        });
    }

    @Override public void clienteDesconectado() {
        ui(new Runnable() {
            @Override public void run() {
                if (capa != null) {
                    capa.accion("Celular desconectado");
                    capa.pregunta(null);
                    capa.marcas(null);
                }
            }
        });
        pendiente = null;
        numerosVisibles = false;
    }

    // ------------------------------------------------------------ Ejecucion de ordenes (hilo "trabajo")

    private void ui(Runnable r) { main.post(r); }

    private void responder(String estado, String mensaje) {
        if (servidor != null) servidor.enviar(Protocolo.linea(Protocolo.RESULTADO, estado, mensaje));
    }

    private void error(String mensaje) {
        responder("error", mensaje);
        final String m = mensaje;
        ui(new Runnable() { @Override public void run() { if (capa != null) capa.accion(m); } });
    }

    private void pausa(long ms) {
        try { Thread.sleep(ms); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
    }

    private void ejecutar(final Comando c) {
        if (c.tipo != Comando.Tipo.CONFIRMAR) cancelarPregunta();
        ui(new Runnable() { @Override public void run() { if (capa != null) capa.accion(c.describir()); } });
        switch (c.tipo) {
            case ABRIR_APP: abrirApp(c.texto); break;
            case BUSCAR: escribirEnCampo(c.texto, true); break;
            case ESCRIBIR: escribirEnCampo(c.texto, false); break;
            case BORRAR: escribirEnCampo("", false); break;
            case IR_A: irA(c.texto); break;
            case ELEGIR_OPCION: elegir(c.numero); break;
            case NUMEROS: mostrarNumeros(c.bandera); break;
            case MOVER: mover(c.texto, c.cantidad); break;
            case VERTICAL: mover(c.texto, c.cantidad); break;
            case SELECCIONAR: seleccionar(c.bandera); break;
            case ATRAS: performGlobalAction(GLOBAL_ACTION_BACK); break;
            case INICIO: performGlobalAction(GLOBAL_ACTION_HOME); break;
            case VOLUMEN_SUBIR: volumen(AudioManager.ADJUST_RAISE, c.cantidad); break;
            case VOLUMEN_BAJAR: volumen(AudioManager.ADJUST_LOWER, c.cantidad); break;
            case VOLUMEN_FIJAR: fijarVolumen(c.numero); break;
            case SILENCIO: volumen(AudioManager.ADJUST_TOGGLE_MUTE, 1); break;
            case MEDIA_PLAY: media(KeyEvent.KEYCODE_MEDIA_PLAY); break;
            case MEDIA_PAUSA: media(KeyEvent.KEYCODE_MEDIA_PAUSE); break;
            case MEDIA_ADELANTAR: media(KeyEvent.KEYCODE_MEDIA_FAST_FORWARD); break;
            case MEDIA_RETROCEDER: media(KeyEvent.KEYCODE_MEDIA_REWIND); break;
            case MEDIA_SIGUIENTE: media(KeyEvent.KEYCODE_MEDIA_NEXT); break;
            case MEDIA_ANTERIOR: media(KeyEvent.KEYCODE_MEDIA_PREVIOUS); break;
            case CANAL_SUBIR:
            case CANAL_BAJAR:
            case CANAL_NUMERO:
                error("Para cambiar de canal conect\u00E1 el Bluetooth");
                break;
            case CONFIRMAR: confirmar(c.bandera); break;
            default: break;
        }
    }

    // ---- Abrir apps ----

    private void abrirApp(String hablado) {
        List<Apps.App> apps = Apps.listar(this);
        List<String> etiquetas = new ArrayList<String>();
        for (Apps.App a : apps) etiquetas.add(a.etiqueta);
        int i = CoincidenciaApps.mejor(hablado, etiquetas);
        if (i < 0) {
            error("No encontr\u00E9 la app " + hablado);
            return;
        }
        Intent in = Apps.intentDe(this, apps.get(i).paquete);
        if (in == null) {
            error("No pude abrir " + apps.get(i).etiqueta);
            return;
        }
        try {
            ocultarNumeros();
            startActivity(in);
            responder("ok", apps.get(i).etiqueta);
        } catch (RuntimeException e) {
            error("No pude abrir " + apps.get(i).etiqueta);
        }
    }

    // ---- Escribir y buscar ----

    private void escribirEnCampo(String texto, boolean enviar) {
        AccessibilityNodeInfo campo = null;
        for (int intento = 0; intento < 4 && campo == null; intento++) {
            AccessibilityNodeInfo raiz = getRootInActiveWindow();
            campo = Pantalla.campoTexto(raiz);
            if (campo == null && intento == 0 && raiz != null) {
                // No hay campo a la vista: se prueba con el icono o boton de buscar
                AccessibilityNodeInfo lupa = Pantalla.buscarPorTexto(raiz, "buscar");
                if (lupa == null) lupa = Pantalla.buscarPorTexto(raiz, "search");
                if (lupa != null) activar(lupa, false);
            }
            if (campo == null) pausa(650);
        }
        if (campo == null) {
            error("No encontr\u00E9 d\u00F3nde escribir");
            return;
        }
        campo.performAction(AccessibilityNodeInfo.ACTION_FOCUS);
        Bundle args = new Bundle();
        args.putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, texto);
        boolean ok = campo.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, args);
        if (!ok) {
            error("No pude escribir ah\u00ED");
            return;
        }
        if (!enviar) {
            responder("ok", "");
            return;
        }
        pausa(300);
        campo.refresh();
        if (Build.VERSION.SDK_INT >= 30
                && campo.performAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_IME_ENTER.getId())) {
            responder("ok", "");
        } else {
            responder("enter", "buscar"); // el celular aprieta Enter por Bluetooth
        }
    }

    // ---- Ir a una etiqueta de la pantalla ----

    private void irA(String etiqueta) {
        AccessibilityNodeInfo raiz = getRootInActiveWindow();
        if (raiz == null) {
            error("No puedo leer la pantalla");
            return;
        }
        final AccessibilityNodeInfo nodo = Pantalla.buscarPorTexto(raiz, etiqueta);
        if (nodo == null) {
            error("No veo \u201C" + etiqueta + "\u201D en pantalla");
            return;
        }
        accionar(nodo, Pantalla.textoCompleto(nodo));
    }

    // ---- Numeros sobre los elementos ----

    private List<Pantalla.Elemento> calcularNumeros() {
        DisplayMetrics dm = getResources().getDisplayMetrics();
        AccessibilityNodeInfo raiz = getRootInActiveWindow();
        List<Pantalla.Elemento> l = Pantalla.seleccionables(raiz, dm.widthPixels, dm.heightPixels, getPackageName());
        numeradas = l;
        if (numerosVisibles) mostrarMarcas(l);
        return l;
    }

    private void mostrarMarcas(List<Pantalla.Elemento> l) {
        final List<Capa.Marca> marcas = new ArrayList<Capa.Marca>();
        for (int i = 0; i < l.size(); i++) marcas.add(new Capa.Marca(new Rect(l.get(i).r), i + 1));
        ui(new Runnable() { @Override public void run() { if (capa != null) capa.marcas(marcas); } });
    }

    private void mostrarNumeros(boolean mostrar) {
        if (mostrar) {
            numerosVisibles = true;
            List<Pantalla.Elemento> l = calcularNumeros();
            mostrarMarcas(l);
            if (l.isEmpty()) error("No encontr\u00E9 nada para numerar");
        } else {
            ocultarNumeros();
        }
        enviarEstado();
    }

    private void ocultarNumeros() {
        boolean estaba = numerosVisibles;
        numerosVisibles = false;
        numeradas = new ArrayList<Pantalla.Elemento>();
        ui(new Runnable() { @Override public void run() { if (capa != null) capa.marcas(null); } });
        if (estaba) enviarEstado();
    }

    private void elegir(int n) {
        List<Pantalla.Elemento> l = numeradas;
        if (!numerosVisibles || l.isEmpty()) l = calcularNumeros();
        if (n < 1 || n > l.size()) {
            error(l.isEmpty() ? "No hay opciones para elegir" : "No hay opci\u00F3n " + n);
            return;
        }
        final AccessibilityNodeInfo nodo = l.get(n - 1).nodo;
        nodo.refresh();
        ocultarNumeros();
        accionar(nodo, Pantalla.textoCompleto(nodo));
    }

    /** Toca el elemento; si es una accion delicada (comprar, instalar...) primero pregunta. */
    private void accionar(final AccessibilityNodeInfo nodo, String texto) {
        if (Pantalla.esSensible(texto)) {
            String resumen = texto.length() > 40 ? texto.substring(0, 40) : texto;
            preguntar(resumen, new Runnable() {
                @Override public void run() { terminarActivacion(nodo); }
            });
        } else {
            terminarActivacion(nodo);
        }
    }

    private void terminarActivacion(AccessibilityNodeInfo nodo) {
        int r = activar(nodo, true);
        if (r == ENTER) responder("enter", "seleccionar");
        else if (r == HECHO) responder("ok", "");
        else error("No pude tocar eso");
    }

    // ---- Seleccion y movimiento ----

    private void seleccionar(boolean forzar) {
        AccessibilityNodeInfo foco = Pantalla.enfocado(getRootInActiveWindow());
        if (forzar) {
            if (foco != null && activar(foco, false) == HECHO) responder("ok", "");
            else error("No pude abrir eso");
            return;
        }
        String texto = foco == null ? "" : Pantalla.textoCompleto(foco);
        if (Pantalla.esSensible(texto)) {
            String resumen = texto.length() > 40 ? texto.substring(0, 40) : texto;
            preguntar(resumen, new Runnable() {
                @Override public void run() { responder("enter", "seleccionar"); }
            });
        } else {
            responder("enter", "seleccionar");
        }
    }

    private void mover(String direccion, int cantidad) {
        int n = Math.max(1, Math.min(cantidad, 20));
        for (int i = 0; i < n; i++) {
            boolean hecho = false;
            if (Build.VERSION.SDK_INT >= 33) {
                int g = "ARRIBA".equals(direccion) ? GLOBAL_ACTION_DPAD_UP
                        : "ABAJO".equals(direccion) ? GLOBAL_ACTION_DPAD_DOWN
                        : "IZQUIERDA".equals(direccion) ? GLOBAL_ACTION_DPAD_LEFT : GLOBAL_ACTION_DPAD_RIGHT;
                hecho = performGlobalAction(g);
            }
            if (!hecho) moverFoco(direccion);
            pausa(120);
        }
    }

    /** Mueve el foco al elemento mas cercano en esa direccion. */
    private void moverFoco(String direccion) {
        DisplayMetrics dm = getResources().getDisplayMetrics();
        AccessibilityNodeInfo raiz = getRootInActiveWindow();
        List<Pantalla.Elemento> l = Pantalla.seleccionables(raiz, dm.widthPixels, dm.heightPixels, getPackageName());
        if (l.isEmpty()) return;
        AccessibilityNodeInfo actual = Pantalla.enfocado(raiz);
        if (actual == null) {
            l.get(0).nodo.performAction(AccessibilityNodeInfo.ACTION_FOCUS);
            return;
        }
        Rect ra = new Rect();
        actual.getBoundsInScreen(ra);
        Pantalla.Elemento mejor = null;
        long mejorPuntos = Long.MAX_VALUE;
        for (Pantalla.Elemento e : l) {
            if (parecido(e.r, ra)) continue;
            long dx = e.r.centerX() - ra.centerX(), dy = e.r.centerY() - ra.centerY();
            long principal, lateral;
            if ("ARRIBA".equals(direccion)) { principal = -dy; lateral = Math.abs(dx); }
            else if ("ABAJO".equals(direccion)) { principal = dy; lateral = Math.abs(dx); }
            else if ("IZQUIERDA".equals(direccion)) { principal = -dx; lateral = Math.abs(dy); }
            else { principal = dx; lateral = Math.abs(dy); }
            if (principal <= 4) continue;
            long puntos = principal + 2 * lateral;
            if (puntos < mejorPuntos) {
                mejorPuntos = puntos;
                mejor = e;
            }
        }
        if (mejor != null) mejor.nodo.performAction(AccessibilityNodeInfo.ACTION_FOCUS);
    }

    private static boolean parecido(Rect a, Rect b) {
        return Math.abs(a.centerX() - b.centerX()) < 6 && Math.abs(a.centerY() - b.centerY()) < 6;
    }

    // ---- Tocar un elemento ----

    /**
     * Intenta tocar el elemento: primero un clic de accesibilidad; si no se puede y se permite, lo deja
     * enfocado para que el celular apriete Enter; como ultimo recurso, un toque en su centro.
     */
    private int activar(AccessibilityNodeInfo nodo, boolean permitirEnter) {
        AccessibilityNodeInfo x = nodo;
        for (int i = 0; i < 6 && x != null; i++) {
            if (x.isClickable() && x.performAction(AccessibilityNodeInfo.ACTION_CLICK)) return HECHO;
            x = x.getParent();
        }
        if (permitirEnter) {
            AccessibilityNodeInfo f = nodo;
            for (int i = 0; i < 4 && f != null; i++) {
                if (f.isFocusable() && f.performAction(AccessibilityNodeInfo.ACTION_FOCUS)) return ENTER;
                f = f.getParent();
            }
        }
        Rect r = new Rect();
        nodo.getBoundsInScreen(r);
        return tocarEn(r.centerX(), r.centerY()) ? HECHO : FALLO;
    }

    private boolean tocarEn(int x, int y) {
        try {
            Path camino = new Path();
            camino.moveTo(x, y);
            GestureDescription g = new GestureDescription.Builder()
                    .addStroke(new GestureDescription.StrokeDescription(camino, 0, 60)).build();
            return dispatchGesture(g, null, null);
        } catch (RuntimeException e) {
            return false;
        }
    }

    // ---- Confirmaciones ----

    private void preguntar(final String texto, Runnable siAcepta) {
        pendiente = siAcepta;
        if (servidor != null) servidor.enviar(Protocolo.linea(Protocolo.PREGUNTA, "Confirm\u00E1s: " + texto));
        ui(new Runnable() { @Override public void run() { if (capa != null) capa.pregunta("Confirm\u00E1s: " + texto); } });
        main.removeCallbacks(vencer);
        main.postDelayed(vencer, 20000);
    }

    private final Runnable vencer = new Runnable() {
        @Override public void run() {
            if (pendiente != null) {
                cancelarPregunta();
                responder("ok", "");
            }
        }
    };

    private void cancelarPregunta() {
        pendiente = null;
        main.removeCallbacks(vencer);
        ui(new Runnable() { @Override public void run() { if (capa != null) capa.pregunta(null); } });
    }

    private void confirmar(boolean si) {
        Runnable p = pendiente;
        cancelarPregunta();
        if (p == null) {
            responder("ok", "");
            return;
        }
        if (si) {
            p.run();
        } else {
            responder("ok", "");
        }
    }

    // ---- Volumen y multimedia (cuando el celular no tiene Bluetooth) ----

    private void volumen(int direccion, int veces) {
        AudioManager am = (AudioManager) getSystemService(AUDIO_SERVICE);
        if (am == null) return;
        int n = Math.max(1, Math.min(veces, 20));
        for (int i = 0; i < n; i++) {
            am.adjustStreamVolume(AudioManager.STREAM_MUSIC, direccion, AudioManager.FLAG_SHOW_UI);
            pausa(60);
        }
    }

    private void fijarVolumen(int porcentaje) {
        AudioManager am = (AudioManager) getSystemService(AUDIO_SERVICE);
        if (am == null) return;
        int max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC);
        int v = Math.round(max * Math.max(0, Math.min(100, porcentaje)) / 100f);
        am.setStreamVolume(AudioManager.STREAM_MUSIC, v, AudioManager.FLAG_SHOW_UI);
    }

    private void media(int tecla) {
        AudioManager am = (AudioManager) getSystemService(AUDIO_SERVICE);
        if (am == null) return;
        am.dispatchMediaKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, tecla));
        am.dispatchMediaKeyEvent(new KeyEvent(KeyEvent.ACTION_UP, tecla));
    }
}
