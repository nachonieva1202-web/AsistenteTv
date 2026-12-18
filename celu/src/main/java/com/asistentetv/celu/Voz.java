package com.asistentetv.celu;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;

import java.util.ArrayList;

/**
 * Reconocimiento de voz en espanol mientras el boton esta apretado.
 * Si el reconocedor corta una frase, se vuelve a abrir solo hasta que se suelte el boton.
 * Todo corre en el hilo principal.
 */
class Voz {

    interface Oyente {
        void parcial(String texto);
        void finalizado(String texto);   // una frase termino (o se solto el boton)
        void nivel(float n);             // 0..1
        void escuchando(boolean si);
        void problema(String mensaje);
    }

    private static final long ESPERA_FINAL_MS = 1500;

    private final Context contexto;
    private final Oyente oyente;
    private final Handler main = new Handler(Looper.getMainLooper());
    private SpeechRecognizer reconocedor;
    private boolean apretado;
    private boolean abierto;
    private String ultimo = "";
    private boolean entregado = true;
    private float nivelSuave;

    Voz(Context c, Oyente o) {
        contexto = c.getApplicationContext();
        oyente = o;
    }

    static boolean disponible(Context c) {
        return SpeechRecognizer.isRecognitionAvailable(c);
    }

    void empezar() {
        if (apretado) return;
        apretado = true;
        ultimo = "";
        entregado = false;
        main.removeCallbacks(cierreForzado);
        oyente.escuchando(true);
        abrir();
    }

    void terminar() {
        if (!apretado) return;
        apretado = false;
        oyente.escuchando(false);
        oyente.nivel(0);
        if (reconocedor != null && abierto) {
            try { reconocedor.stopListening(); } catch (RuntimeException e) { /* ya estaba cerrado */ }
            main.postDelayed(cierreForzado, ESPERA_FINAL_MS);
        } else {
            entregarFinal(ultimo);
        }
    }

    void destruir() {
        apretado = false;
        main.removeCallbacksAndMessages(null);
        if (reconocedor != null) {
            try { reconocedor.destroy(); } catch (RuntimeException e) { /* nada */ }
            reconocedor = null;
        }
        abierto = false;
    }

    /** Si el reconocedor no responde despues de soltar, se usa lo ultimo que se entendio. */
    private final Runnable cierreForzado = new Runnable() {
        @Override public void run() {
            entregarFinal(ultimo);
            cerrar();
        }
    };

    private void entregarFinal(String texto) {
        if (entregado) return;
        entregado = true;
        oyente.finalizado(texto == null ? "" : texto);
    }

    private void cerrar() {
        abierto = false;
        if (reconocedor != null) {
            try { reconocedor.cancel(); } catch (RuntimeException e) { /* nada */ }
            try { reconocedor.destroy(); } catch (RuntimeException e) { /* nada */ }
            reconocedor = null;
        }
    }

    private void abrir() {
        if (!apretado) return;
        if (reconocedor == null) {
            try {
                reconocedor = SpeechRecognizer.createSpeechRecognizer(contexto);
            } catch (RuntimeException e) {
                reconocedor = null;
            }
            if (reconocedor == null) {
                apretado = false;
                oyente.escuchando(false);
                oyente.problema("Este celular no tiene reconocimiento de voz");
                return;
            }
            reconocedor.setRecognitionListener(escucha);
        }
        Intent i = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "es-AR");
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "es-AR");
        i.putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true);
        i.putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1);
        i.putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, contexto.getPackageName());
        try {
            reconocedor.startListening(i);
            abierto = true;
        } catch (RuntimeException e) {
            cerrar();
            reabrirLuego(300);
        }
    }

    private void reabrirLuego(long ms) {
        main.postDelayed(new Runnable() {
            @Override public void run() { abrir(); }
        }, ms);
    }

    private final RecognitionListener escucha = new RecognitionListener() {
        @Override public void onReadyForSpeech(Bundle params) { }

        @Override public void onBeginningOfSpeech() { }

        @Override public void onRmsChanged(float rmsdB) {
            // rmsdB va aproximadamente de -2 a 10
            float n = Math.max(0f, Math.min(1f, (rmsdB + 2f) / 12f));
            nivelSuave = n > nivelSuave ? n : nivelSuave * 0.7f + n * 0.3f;
            if (apretado) oyente.nivel(nivelSuave);
        }

        @Override public void onBufferReceived(byte[] buffer) { }

        @Override public void onEndOfSpeech() { }

        @Override public void onPartialResults(Bundle partialResults) {
            String t = primero(partialResults);
            if (t.isEmpty()) return;
            ultimo = t;
            if (apretado) oyente.parcial(t);
        }

        @Override public void onResults(Bundle results) {
            String t = primero(results);
            if (t.isEmpty()) t = ultimo;
            abierto = false;
            if (apretado) {
                // El reconocedor cerro una frase pero el boton sigue apretado: se entrega y se sigue
                entregado = false;
                entregarFinal(t);
                ultimo = "";
                entregado = false;
                cerrar();
                reabrirLuego(120);
            } else {
                main.removeCallbacks(cierreForzado);
                entregarFinal(t);
                cerrar();
            }
        }

        @Override public void onError(int error) {
            abierto = false;
            if (apretado) {
                if (error == SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS) {
                    apretado = false;
                    oyente.escuchando(false);
                    oyente.problema("Falta el permiso del micr\u00F3fono");
                    cerrar();
                    return;
                }
                if (error == SpeechRecognizer.ERROR_NETWORK || error == SpeechRecognizer.ERROR_NETWORK_TIMEOUT
                        || error == SpeechRecognizer.ERROR_SERVER) {
                    oyente.problema("El reconocimiento de voz necesita internet");
                }
                // Silencio o frase no entendida: se vuelve a abrir mientras siga apretado
                if (!ultimo.isEmpty()) {
                    entregado = false;
                    entregarFinal(ultimo);
                    ultimo = "";
                    entregado = false;
                }
                cerrar();
                reabrirLuego(error == SpeechRecognizer.ERROR_RECOGNIZER_BUSY ? 500 : 150);
            } else {
                main.removeCallbacks(cierreForzado);
                entregarFinal(ultimo);
                cerrar();
            }
        }

        @Override public void onEvent(int eventType, Bundle params) { }
    };

    private static String primero(Bundle b) {
        if (b == null) return "";
        ArrayList<String> l = b.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
        return l == null || l.isEmpty() || l.get(0) == null ? "" : l.get(0).trim();
    }
}
