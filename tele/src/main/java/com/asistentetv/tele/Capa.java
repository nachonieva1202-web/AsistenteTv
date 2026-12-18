package com.asistentetv.tele;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.os.SystemClock;
import android.text.TextPaint;
import android.text.TextUtils;
import android.view.View;

import java.util.ArrayList;
import java.util.List;

/**
 * Todo lo que se dibuja encima de la pantalla de la tele: la burbuja rosa con el atomo blanco que
 * irradia ondas mientras escucha, la frase entendida, los numeros sobre los elementos, las preguntas
 * de confirmacion y el codigo de emparejamiento. No recibe toques ni foco.
 */
class Capa extends View {

    private static final int PRINCIPAL = 0xFFA92E63, ACENTO = 0xFFE96A8E, SUAVE = 0xFFF3A0B8;
    private static final int TARJETA = 0xFFFDEFF3, TEXTO = 0xFF4A1230;
    private static final long VISIBLE_MS = 4500, DESVANECER_MS = 700;

    static final class Marca {
        final Rect r;
        final int numero;

        Marca(Rect r, int numero) {
            this.r = r;
            this.numero = numero;
        }
    }

    private final Paint pincel = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final TextPaint letra = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final RectF caja = new RectF();
    private final float d;

    private boolean escuchando;
    private String frase = "";
    private String accion = "";
    private String pregunta;
    private String codigo;
    private List<Marca> marcas = new ArrayList<Marca>();
    private long ultimaActividad;

    Capa(Context c) {
        super(c);
        d = c.getResources().getDisplayMetrics().density;
        setLayerType(LAYER_TYPE_HARDWARE, null);
    }

    // ---- Estado (siempre desde el hilo principal) ----

    void escuchando(boolean si) {
        escuchando = si;
        if (si) frase = "";
        tocar();
    }

    void frase(String t) {
        frase = t == null ? "" : t;
        tocar();
    }

    void accion(String t) {
        accion = t == null ? "" : t;
        tocar();
    }

    void pregunta(String t) {
        pregunta = t;
        tocar();
    }

    void codigo(String c) {
        codigo = c;
        tocar();
    }

    void marcas(List<Marca> m) {
        marcas = m == null ? new ArrayList<Marca>() : m;
        invalidate();
    }

    private void tocar() {
        ultimaActividad = SystemClock.uptimeMillis();
        invalidate();
    }

    private float alfaBurbuja() {
        if (escuchando || pregunta != null) return 1f;
        long pasado = SystemClock.uptimeMillis() - ultimaActividad;
        if (pasado < VISIBLE_MS) return 1f;
        if (pasado > VISIBLE_MS + DESVANECER_MS) return 0f;
        return 1f - (pasado - VISIBLE_MS) / (float) DESVANECER_MS;
    }

    // ---- Dibujo ----

    @Override protected void onDraw(Canvas canvas) {
        int[] pos = new int[2];
        getLocationOnScreen(pos);

        canvas.save();
        canvas.translate(-pos[0], -pos[1]);
        dibujarMarcas(canvas);
        canvas.restore();

        float alfa = alfaBurbuja();
        boolean animar = escuchando;
        if (alfa > 0f) {
            dibujarBurbuja(canvas, alfa);
            animar = true;
        }
        if (pregunta != null) dibujarPregunta(canvas);
        if (codigo != null) dibujarCodigo(canvas);
        if (animar) postInvalidateOnAnimation();
    }

    private void dibujarBurbuja(Canvas canvas, float alfa) {
        float w = getWidth();
        float radio = 34 * d;
        float cx = w - 48 * d - radio, cy = 48 * d + radio;
        int a255 = Math.round(255 * alfa);

        if (escuchando) {
            // Ondas: de mas intensas y rosa fuerte (cerca) a mas suaves y claras (lejos)
            float t = (SystemClock.uptimeMillis() % 1800) / 1800f;
            for (int i = 0; i < 3; i++) {
                float f = (t + i / 3f) % 1f;
                float r = radio * (1.05f + f * 1.9f);
                int color = mezclar(PRINCIPAL, SUAVE, f);
                int alfaOnda = Math.round(190 * (1f - f));
                pincel.setStyle(Paint.Style.FILL);
                pincel.setShader(null);
                pincel.setColor(conAlfa(color, alfaOnda / 3));
                canvas.drawCircle(cx, cy, r, pincel);
                pincel.setStyle(Paint.Style.STROKE);
                pincel.setStrokeWidth(3 * d);
                pincel.setColor(conAlfa(color, alfaOnda));
                canvas.drawCircle(cx, cy, r, pincel);
            }
        }

        float pulso = escuchando ? 1f + 0.05f * (float) Math.sin(SystemClock.uptimeMillis() / 140.0) : 1f;
        float r = radio * pulso;

        pincel.setStyle(Paint.Style.FILL);
        pincel.setShader(null);
        pincel.setColor(conAlfa(0xFF7A1F48, Math.round(60 * alfa)));
        canvas.drawCircle(cx, cy + 3 * d, r, pincel);
        pincel.setShader(new LinearGradient(cx - r, cy - r, cx + r, cy + r, conAlfa(ACENTO, a255),
                conAlfa(PRINCIPAL, a255), Shader.TileMode.CLAMP));
        canvas.drawCircle(cx, cy, r, pincel);
        pincel.setShader(null);

        // Atomo blanco: tres orbitas y solo el punto del centro
        pincel.setStyle(Paint.Style.STROKE);
        pincel.setStrokeWidth(2.4f * d);
        pincel.setColor(conAlfa(Color.WHITE, a255));
        for (int i = 0; i < 3; i++) {
            canvas.save();
            canvas.rotate(i * 60, cx, cy);
            caja.set(cx - r * 0.62f, cy - r * 0.24f, cx + r * 0.62f, cy + r * 0.24f);
            canvas.drawOval(caja, pincel);
            canvas.restore();
        }
        pincel.setStyle(Paint.Style.FILL);
        canvas.drawCircle(cx, cy, r * 0.15f, pincel);

        // Frase entendida y orden, a la izquierda de la burbuja
        float derecha = cx - radio - 18 * d;
        float y = cy - 22 * d;
        if (!frase.isEmpty()) {
            y = pastilla(canvas, "\u201C" + frase + "\u201D", derecha, y, TARJETA, TEXTO, alfa, false) + 8 * d;
        }
        if (!accion.isEmpty()) {
            pastilla(canvas, accion, derecha, y, PRINCIPAL, Color.WHITE, alfa, true);
        }
    }

    /** Dibuja una pastilla con texto alineada a la derecha. Devuelve el borde inferior. */
    private float pastilla(Canvas canvas, String texto, float derecha, float arriba, int fondo, int color,
                           float alfa, boolean negrita) {
        letra.setTextSize(20 * d);
        letra.setTypeface(negrita ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
        letra.setColor(color);
        float maximo = Math.min(getWidth() * 0.55f, 640 * d);
        CharSequence t = TextUtils.ellipsize(texto, letra, maximo, TextUtils.TruncateAt.START);
        float ancho = letra.measureText(t, 0, t.length());
        float padX = 20 * d, alto = 44 * d;
        caja.set(derecha - ancho - padX * 2, arriba, derecha, arriba + alto);
        pincel.setStyle(Paint.Style.FILL);
        pincel.setShader(null);
        pincel.setColor(conAlfa(fondo, Math.round(238 * alfa)));
        canvas.drawRoundRect(caja, alto / 2, alto / 2, pincel);
        letra.setAlpha(Math.round(255 * alfa));
        canvas.drawText(t, 0, t.length(), caja.left + padX, caja.centerY() + letra.getTextSize() * 0.35f, letra);
        return caja.bottom;
    }

    private void dibujarMarcas(Canvas canvas) {
        for (Marca m : marcas) {
            pincel.setShader(null);
            pincel.setStyle(Paint.Style.STROKE);
            pincel.setStrokeWidth(2.5f * d);
            pincel.setColor(conAlfa(ACENTO, 190));
            caja.set(m.r);
            canvas.drawRoundRect(caja, 8 * d, 8 * d, pincel);

            float r = 17 * d;
            float cx = Math.max(r + 2 * d, m.r.left + r * 0.9f);
            float cy = Math.max(r + 2 * d, m.r.top + r * 0.9f);
            pincel.setStyle(Paint.Style.FILL);
            pincel.setColor(PRINCIPAL);
            canvas.drawCircle(cx, cy, r, pincel);
            pincel.setStyle(Paint.Style.STROKE);
            pincel.setStrokeWidth(2 * d);
            pincel.setColor(Color.WHITE);
            canvas.drawCircle(cx, cy, r, pincel);
            letra.setTextSize((m.numero > 9 ? 16 : 20) * d);
            letra.setTypeface(Typeface.DEFAULT_BOLD);
            letra.setColor(Color.WHITE);
            letra.setAlpha(255);
            String s = String.valueOf(m.numero);
            canvas.drawText(s, cx - letra.measureText(s) / 2, cy + letra.getTextSize() * 0.35f, letra);
        }
    }

    private void dibujarPregunta(Canvas canvas) {
        letra.setTextSize(28 * d);
        letra.setTypeface(Typeface.DEFAULT_BOLD);
        letra.setColor(TEXTO);
        letra.setAlpha(255);
        float maximo = getWidth() * 0.7f;
        CharSequence t = TextUtils.ellipsize("\u00BF" + pregunta + "?", letra, maximo, TextUtils.TruncateAt.END);
        float ancho = Math.max(letra.measureText(t, 0, t.length()), 320 * d);
        float w = ancho + 80 * d, h = 120 * d;
        float x = (getWidth() - w) / 2f, y = getHeight() - h - 60 * d;
        caja.set(x, y, x + w, y + h);
        pincel.setStyle(Paint.Style.FILL);
        pincel.setShader(null);
        pincel.setColor(conAlfa(TARJETA, 245));
        canvas.drawRoundRect(caja, 30 * d, 30 * d, pincel);
        canvas.drawText(t, 0, t.length(), caja.centerX() - letra.measureText(t, 0, t.length()) / 2f,
                y + 50 * d, letra);
        letra.setTextSize(22 * d);
        letra.setTypeface(Typeface.DEFAULT);
        letra.setColor(PRINCIPAL);
        String s = "Dec\u00ED \u201Cs\u00ED\u201D o \u201Cno\u201D";
        canvas.drawText(s, caja.centerX() - letra.measureText(s) / 2f, y + 92 * d, letra);
    }

    private void dibujarCodigo(Canvas canvas) {
        float w = 560 * d, h = 250 * d;
        float x = (getWidth() - w) / 2f, y = (getHeight() - h) / 2f;
        caja.set(x, y, x + w, y + h);
        pincel.setStyle(Paint.Style.FILL);
        pincel.setShader(null);
        pincel.setColor(conAlfa(TARJETA, 250));
        canvas.drawRoundRect(caja, 36 * d, 36 * d, pincel);
        letra.setTypeface(Typeface.DEFAULT);
        letra.setAlpha(255);
        letra.setTextSize(24 * d);
        letra.setColor(TEXTO);
        String t = "C\u00F3digo para emparejar el celular";
        canvas.drawText(t, caja.centerX() - letra.measureText(t) / 2f, y + 52 * d, letra);
        letra.setTypeface(Typeface.DEFAULT_BOLD);
        letra.setTextSize(96 * d);
        letra.setColor(PRINCIPAL);
        String sep = codigo.length() == 4 ? codigo.substring(0, 1) + " " + codigo.substring(1, 2) + " "
                + codigo.substring(2, 3) + " " + codigo.substring(3) : codigo;
        canvas.drawText(sep, caja.centerX() - letra.measureText(sep) / 2f, y + 170 * d, letra);
        letra.setTypeface(Typeface.DEFAULT);
        letra.setTextSize(20 * d);
        letra.setColor(conAlfa(TEXTO, 190));
        String u = "Escribilo en la app del celu";
        canvas.drawText(u, caja.centerX() - letra.measureText(u) / 2f, y + 220 * d, letra);
    }

    private static int conAlfa(int color, int alfa) {
        return Color.argb(Math.max(0, Math.min(255, alfa)), Color.red(color), Color.green(color), Color.blue(color));
    }

    private static int mezclar(int a, int b, float t) {
        return Color.rgb(
                Math.round(Color.red(a) + (Color.red(b) - Color.red(a)) * t),
                Math.round(Color.green(a) + (Color.green(b) - Color.green(a)) * t),
                Math.round(Color.blue(a) + (Color.blue(b) - Color.blue(a)) * t));
    }
}
