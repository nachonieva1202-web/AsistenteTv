package com.asistentetv.celu;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.View;

/** Globo alargado con barras verticales que siguen la intensidad de la voz. */
class VistaOnda extends View {

    private static final int BARRAS = 21;

    private final Paint pincel = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF caja = new RectF();
    private final float[] alturas = new float[BARRAS];
    private final float[] forma = new float[BARRAS];
    private boolean activo;
    private float nivel;

    VistaOnda(Context c) {
        super(c);
        // Las barras del centro crecen mas que las de los lados
        for (int i = 0; i < BARRAS; i++) {
            float d = Math.abs(i - (BARRAS - 1) / 2f) / ((BARRAS - 1) / 2f);
            forma[i] = 1f - 0.65f * d * d;
        }
    }

    void activo(boolean a) {
        activo = a;
        if (!a) nivel = 0;
        invalidate();
    }

    void nivel(float n) {
        nivel = n;
        invalidate();
    }

    @Override protected void onDraw(Canvas canvas) {
        float w = getWidth(), h = getHeight();
        pincel.setStyle(Paint.Style.FILL);
        pincel.setColor(Tema.conAlfa(Tema.TARJETA, 235));
        caja.set(0, 0, w, h);
        canvas.drawRoundRect(caja, h / 2f, h / 2f, pincel);

        float margen = h * 0.55f;
        float ancho = w - margen * 2;
        float paso = ancho / (BARRAS - 1);
        float grosor = Math.min(paso * 0.55f, h * 0.12f);
        float maximo = h * 0.70f;
        float minimo = grosor;

        boolean seguir = false;
        for (int i = 0; i < BARRAS; i++) {
            // Cada barra se acerca a su objetivo: da el efecto de olas
            float azar = activo ? (0.55f + 0.45f * (float) Math.abs(Math.sin(i * 1.7 + System.nanoTime() / 1.4e8))) : 0f;
            float objetivo = activo ? minimo + (maximo - minimo) * Math.min(1f, nivel * 1.15f) * forma[i] * azar : minimo;
            alturas[i] += (objetivo - alturas[i]) * 0.35f;
            if (Math.abs(objetivo - alturas[i]) > 0.5f) seguir = true;
            float x = margen + paso * i;
            float alto = Math.max(minimo, alturas[i]);
            pincel.setColor(activo ? Tema.PRINCIPAL : Tema.SUAVE);
            caja.set(x - grosor / 2, h / 2f - alto / 2, x + grosor / 2, h / 2f + alto / 2);
            canvas.drawRoundRect(caja, grosor / 2, grosor / 2, pincel);
        }
        if (activo || seguir) postInvalidateOnAnimation();
    }
}
