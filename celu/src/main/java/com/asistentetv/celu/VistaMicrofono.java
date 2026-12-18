package com.asistentetv.celu;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.view.MotionEvent;
import android.view.View;

/** Boton redondo central. Se mantiene apretado para hablar y al soltarlo se apaga. */
class VistaMicrofono extends View {

    interface Oyente {
        void alApretar();
        void alSoltar();
    }

    private final Paint pincel = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path camino = new Path();
    private final RectF caja = new RectF();
    private Oyente oyente;
    private boolean activo;
    private float nivel;       // 0..1 intensidad de la voz
    private float fase;        // animacion de los halos

    VistaMicrofono(Context c) {
        super(c);
        setClickable(true);
    }

    void oyente(Oyente o) { oyente = o; }

    void nivel(float n) {
        // Sube rapido y baja suave
        nivel = n > nivel ? n : nivel * 0.8f + n * 0.2f;
        if (activo) invalidate();
    }

    boolean activo() { return activo; }

    void activo(boolean a) {
        activo = a;
        if (!a) nivel = 0;
        invalidate();
    }

    @Override public boolean onTouchEvent(MotionEvent e) {
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                getParent().requestDisallowInterceptTouchEvent(true);
                if (oyente != null) oyente.alApretar();
                return true;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                if (oyente != null) oyente.alSoltar();
                return true;
            default:
                return true;
        }
    }

    @Override protected void onDraw(Canvas canvas) {
        float w = getWidth(), h = getHeight();
        float cx = w / 2f, cy = h / 2f;
        float r = Math.min(w, h) * 0.30f;

        if (activo) {
            // Halos que se expanden, de mas intensos a mas suaves
            fase = (fase + 0.012f) % 1f;
            for (int i = 0; i < 3; i++) {
                float f = (fase + i / 3f) % 1f;
                float rr = r * (1.05f + f * 0.9f + nivel * 0.25f);
                int alfa = (int) (150 * (1f - f));
                pincel.setStyle(Paint.Style.FILL);
                pincel.setColor(Tema.conAlfa(Tema.ACENTO, alfa));
                canvas.drawCircle(cx, cy, rr, pincel);
            }
            postInvalidateOnAnimation();
        }

        // Sombra suave y circulo principal
        pincel.setStyle(Paint.Style.FILL);
        pincel.setColor(Tema.conAlfa(Tema.OSCURO, 40));
        canvas.drawCircle(cx, cy + r * 0.08f, r * 1.04f, pincel);
        pincel.setColor(activo ? Tema.PRINCIPAL : Tema.ACENTO);
        canvas.drawCircle(cx, cy, r * (1f + nivel * 0.08f), pincel);

        // Icono del microfono
        float u = r / 40f;
        pincel.setColor(Tema.BLANCO);
        caja.set(cx - 9 * u, cy - 22 * u, cx + 9 * u, cy + 6 * u);
        canvas.drawRoundRect(caja, 9 * u, 9 * u, pincel);
        pincel.setStyle(Paint.Style.STROKE);
        pincel.setStrokeWidth(3.2f * u);
        pincel.setStrokeCap(Paint.Cap.ROUND);
        caja.set(cx - 16 * u, cy - 14 * u, cx + 16 * u, cy + 18 * u);
        camino.reset();
        camino.addArc(caja, 0, 180);
        canvas.drawPath(camino, pincel);
        canvas.drawLine(cx, cy + 18 * u, cx, cy + 26 * u, pincel);
        canvas.drawLine(cx - 7 * u, cy + 26 * u, cx + 7 * u, cy + 26 * u, pincel);
    }
}
