package com.asistentetv.celu;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.View;

/** Las tres lineas del menu. */
class VistaHamburguesa extends View {
    private final Paint pincel = new Paint(Paint.ANTI_ALIAS_FLAG);

    VistaHamburguesa(Context c) {
        super(c);
        pincel.setColor(Tema.PRINCIPAL);
        pincel.setStyle(Paint.Style.STROKE);
        pincel.setStrokeCap(Paint.Cap.ROUND);
        pincel.setStrokeWidth(Tema.dpf(c, 3));
        setClickable(true);
        setContentDescription("Men\u00FA");
    }

    @Override protected void onDraw(Canvas canvas) {
        float w = getWidth(), h = getHeight();
        float ancho = Math.min(w, h) * 0.5f;
        float x0 = w / 2f - ancho / 2f, x1 = w / 2f + ancho / 2f;
        float sep = ancho * 0.34f;
        canvas.drawLine(x0, h / 2f - sep, x1, h / 2f - sep, pincel);
        canvas.drawLine(x0, h / 2f, x1, h / 2f, pincel);
        canvas.drawLine(x0, h / 2f + sep, x1, h / 2f + sep, pincel);
    }
}
