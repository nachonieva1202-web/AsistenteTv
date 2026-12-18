package com.asistentetv.celu;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Colores y ayudas para armar la interfaz rosa sin archivos de diseno. */
final class Tema {
    private Tema() {}

    static final int FONDO = 0xFFF8D3DD;
    static final int TARJETA = 0xFFFDEFF3;
    static final int PRINCIPAL = 0xFFA92E63;
    static final int ACENTO = 0xFFE96A8E;
    static final int SUAVE = 0xFFF3A0B8;
    static final int TEXTO = 0xFF4A1230;
    static final int OSCURO = 0xFF7A1F48;
    static final int BLANCO = 0xFFFFFFFF;

    static int dp(Context c, float v) {
        return Math.round(v * c.getResources().getDisplayMetrics().density);
    }

    static float dpf(Context c, float v) {
        return v * c.getResources().getDisplayMetrics().density;
    }

    static GradientDrawable redondo(Context c, int color, float radioDp) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dpf(c, radioDp));
        return d;
    }

    static GradientDrawable circulo(int color) {
        GradientDrawable d = new GradientDrawable();
        d.setShape(GradientDrawable.OVAL);
        d.setColor(color);
        return d;
    }

    static int conAlfa(int color, int alfa) {
        return Color.argb(alfa, Color.red(color), Color.green(color), Color.blue(color));
    }

    static TextView texto(Context c, String s, float sp, int color, boolean negrita) {
        TextView t = new TextView(c);
        t.setText(s);
        t.setTextSize(sp);
        t.setTextColor(color);
        if (negrita) t.setTypeface(Typeface.DEFAULT_BOLD);
        return t;
    }

    /** Fila tocable de menu: texto grande y una descripcion chica opcional. */
    static LinearLayout fila(Context c, String titulo, String detalle, View.OnClickListener al) {
        LinearLayout f = new LinearLayout(c);
        f.setOrientation(LinearLayout.VERTICAL);
        f.setGravity(Gravity.CENTER_VERTICAL);
        f.setPadding(dp(c, 18), dp(c, 12), dp(c, 18), dp(c, 12));
        f.setMinimumHeight(dp(c, 56));
        f.addView(texto(c, titulo, 16, TEXTO, false));
        if (detalle != null && !detalle.isEmpty()) {
            TextView d = texto(c, detalle, 12.5f, Tema.conAlfa(TEXTO, 170), false);
            f.addView(d);
        }
        if (al != null) {
            f.setClickable(true);
            f.setOnClickListener(al);
        }
        return f;
    }

    static GradientDrawable tarjeta(Context c) {
        return redondo(c, TARJETA, 20);
    }

    static LinearLayout.LayoutParams lp(int w, int h) {
        return new LinearLayout.LayoutParams(w, h);
    }

    static final int MATCH = ViewGroup.LayoutParams.MATCH_PARENT;
    static final int WRAP = ViewGroup.LayoutParams.WRAP_CONTENT;
}
