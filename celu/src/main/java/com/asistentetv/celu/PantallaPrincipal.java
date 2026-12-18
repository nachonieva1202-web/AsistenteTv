package com.asistentetv.celu;

import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Pantalla del asistente: microfono al centro y la onda de voz abajo. */
class PantallaPrincipal extends LinearLayout {

    final VistaMicrofono mic;
    final VistaOnda onda;
    private final TextView frase;
    private final TextView accion;
    private final TextView estado;

    PantallaPrincipal(MainActivity a) {
        super(a);
        setOrientation(VERTICAL);

        addView(Barra.crear(a, "Asistente TV"), new LayoutParams(Tema.MATCH, Tema.WRAP));

        estado = Tema.texto(a, "", 13, Tema.conAlfa(Tema.TEXTO, 190), false);
        estado.setGravity(Gravity.CENTER);
        estado.setPadding(Tema.dp(a, 24), Tema.dp(a, 4), Tema.dp(a, 24), 0);
        addView(estado, new LayoutParams(Tema.MATCH, Tema.WRAP));

        addView(new android.view.View(a), new LayoutParams(Tema.MATCH, 0, 1));

        mic = new VistaMicrofono(a);
        LayoutParams mp = new LayoutParams(Tema.dp(a, 300), Tema.dp(a, 300));
        mp.gravity = Gravity.CENTER_HORIZONTAL;
        addView(mic, mp);

        frase = Tema.texto(a, "Mantené apretado y hablá", 18, Tema.TEXTO, false);
        frase.setGravity(Gravity.CENTER);
        frase.setMinLines(2);
        frase.setPadding(Tema.dp(a, 28), Tema.dp(a, 4), Tema.dp(a, 28), 0);
        addView(frase, new LayoutParams(Tema.MATCH, Tema.WRAP));

        accion = Tema.texto(a, "", 14, Tema.BLANCO, true);
        accion.setGravity(Gravity.CENTER);
        accion.setPadding(Tema.dp(a, 18), Tema.dp(a, 8), Tema.dp(a, 18), Tema.dp(a, 8));
        accion.setBackground(Tema.redondo(a, Tema.PRINCIPAL, 20));
        accion.setVisibility(INVISIBLE);
        LayoutParams ap = new LayoutParams(Tema.WRAP, Tema.WRAP);
        ap.gravity = Gravity.CENTER_HORIZONTAL;
        ap.topMargin = Tema.dp(a, 6);
        addView(accion, ap);

        addView(new android.view.View(a), new LayoutParams(Tema.MATCH, 0, 1));

        onda = new VistaOnda(a);
        LayoutParams op = new LayoutParams(Tema.MATCH, Tema.dp(a, 68));
        op.setMargins(Tema.dp(a, 28), 0, Tema.dp(a, 28), Tema.dp(a, 30));
        addView(onda, op);
    }

    void estado(String s) { estado.setText(s); }

    void frase(String s) {
        frase.setText(s == null || s.isEmpty() ? "Mantené apretado y hablá" : "\u201C" + s + "\u201D");
    }

    void accion(String s) {
        if (s == null || s.isEmpty()) {
            accion.setVisibility(INVISIBLE);
        } else {
            accion.setText(s);
            accion.setVisibility(VISIBLE);
        }
    }
}
