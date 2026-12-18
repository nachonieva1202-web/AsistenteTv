package com.asistentetv.celu;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.os.Handler;
import android.os.Looper;
import android.view.MotionEvent;
import android.view.View;

/** Cruz de flechas con OK al centro. Mantener apretada una flecha la repite. */
class VistaFlechas extends View {

    static final int ARRIBA = 0, DERECHA = 1, ABAJO = 2, IZQUIERDA = 3, OK = 4;

    interface Oyente { void alTocar(int boton); }

    private final Paint pincel = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path camino = new Path();
    private final Handler main = new Handler(Looper.getMainLooper());
    private final Oyente oyente;
    private int apretado = -1;

    private final Runnable repetir = new Runnable() {
        @Override public void run() {
            if (apretado >= 0 && apretado != OK) {
                oyente.alTocar(apretado);
                main.postDelayed(this, 140);
            }
        }
    };

    VistaFlechas(Context c, Oyente o) {
        super(c);
        oyente = o;
    }

    private float radio() { return Math.min(getWidth(), getHeight()) * 0.46f; }

    private int botonEn(float x, float y) {
        float dx = x - getWidth() / 2f, dy = y - getHeight() / 2f;
        float d = (float) Math.hypot(dx, dy);
        float r = radio();
        if (d > r) return -1;
        if (d < r * 0.36f) return OK;
        if (Math.abs(dx) > Math.abs(dy)) return dx > 0 ? DERECHA : IZQUIERDA;
        return dy > 0 ? ABAJO : ARRIBA;
    }

    @Override public boolean onTouchEvent(MotionEvent e) {
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                apretado = botonEn(e.getX(), e.getY());
                if (apretado >= 0) {
                    oyente.alTocar(apretado);
                    main.removeCallbacks(repetir);
                    if (apretado != OK) main.postDelayed(repetir, 400);
                }
                invalidate();
                return true;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                apretado = -1;
                main.removeCallbacks(repetir);
                invalidate();
                return true;
            default:
                return true;
        }
    }

    @Override protected void onDetachedFromWindow() {
        main.removeCallbacks(repetir);
        super.onDetachedFromWindow();
    }

    @Override protected void onDraw(Canvas canvas) {
        float cx = getWidth() / 2f, cy = getHeight() / 2f, r = radio();
        pincel.setStyle(Paint.Style.FILL);
        pincel.setColor(Tema.conAlfa(Tema.OSCURO, 35));
        canvas.drawCircle(cx, cy + r * 0.03f, r * 1.02f, pincel);
        pincel.setColor(Tema.TARJETA);
        canvas.drawCircle(cx, cy, r, pincel);

        // Flecha apretada resaltada
        if (apretado >= 0 && apretado != OK) {
            pincel.setColor(Tema.SUAVE);
            float ang = apretado == ARRIBA ? 225 : apretado == DERECHA ? 315 : apretado == ABAJO ? 45 : 135;
            canvas.drawArc(cx - r, cy - r, cx + r, cy + r, ang, 90, true, pincel);
            pincel.setColor(Tema.TARJETA);
            canvas.drawCircle(cx, cy, r * 0.36f, pincel);
        }

        // Boton OK
        pincel.setColor(apretado == OK ? Tema.OSCURO : Tema.PRINCIPAL);
        canvas.drawCircle(cx, cy, r * 0.30f, pincel);
        pincel.setColor(Tema.BLANCO);
        pincel.setTextAlign(Paint.Align.CENTER);
        pincel.setTextSize(r * 0.18f);
        pincel.setFakeBoldText(true);
        canvas.drawText("OK", cx, cy + r * 0.065f, pincel);
        pincel.setFakeBoldText(false);

        // Flechas
        pincel.setStyle(Paint.Style.STROKE);
        pincel.setStrokeCap(Paint.Cap.ROUND);
        pincel.setStrokeJoin(Paint.Join.ROUND);
        pincel.setStrokeWidth(r * 0.05f);
        pincel.setColor(Tema.PRINCIPAL);
        float a = r * 0.10f, d = r * 0.66f;
        chevron(canvas, cx, cy - d, a, 0);
        chevron(canvas, cx + d, cy, a, 1);
        chevron(canvas, cx, cy + d, a, 2);
        chevron(canvas, cx - d, cy, a, 3);
        pincel.setStyle(Paint.Style.FILL);
    }

    private void chevron(Canvas c, float x, float y, float a, int dir) {
        camino.reset();
        switch (dir) {
            case 0: camino.moveTo(x - a * 1.6f, y + a); camino.lineTo(x, y - a); camino.lineTo(x + a * 1.6f, y + a); break;
            case 2: camino.moveTo(x - a * 1.6f, y - a); camino.lineTo(x, y + a); camino.lineTo(x + a * 1.6f, y - a); break;
            case 1: camino.moveTo(x - a, y - a * 1.6f); camino.lineTo(x + a, y); camino.lineTo(x - a, y + a * 1.6f); break;
            default: camino.moveTo(x + a, y - a * 1.6f); camino.lineTo(x - a, y); camino.lineTo(x + a, y + a * 1.6f); break;
        }
        c.drawPath(camino, pincel);
    }
}
