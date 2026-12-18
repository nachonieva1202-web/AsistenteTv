package com.asistentetv.celu;

import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Barra superior: las tres lineas del menu a la izquierda y un titulo. */
final class Barra {
    private Barra() {}

    static LinearLayout crear(final MainActivity a, String titulo) {
        LinearLayout b = new LinearLayout(a);
        b.setOrientation(LinearLayout.HORIZONTAL);
        b.setGravity(Gravity.CENTER_VERTICAL);
        b.setPadding(Tema.dp(a, 8), Tema.dp(a, 6), Tema.dp(a, 16), Tema.dp(a, 6));
        VistaHamburguesa h = new VistaHamburguesa(a);
        h.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { a.abrirMenu(); }
        });
        b.addView(h, new LinearLayout.LayoutParams(Tema.dp(a, 52), Tema.dp(a, 52)));
        TextView t = Tema.texto(a, titulo, 20, Tema.TEXTO, true);
        t.setPadding(Tema.dp(a, 4), 0, 0, 0);
        b.addView(t, new LinearLayout.LayoutParams(0, Tema.WRAP, 1));
        return b;
    }
}
