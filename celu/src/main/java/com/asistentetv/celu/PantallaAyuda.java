package com.asistentetv.celu;

import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** Lista corta de frases de ejemplo. */
class PantallaAyuda extends LinearLayout {

    private static final String[][] SECCIONES = {
        {"Abrir apps", "\u201CAbr\u00ED YouTube\u201D \u00B7 \u201CPon\u00E9 Netflix\u201D \u00B7 \u201CAbr\u00ED los canales\u201D (Televisi\u00F3n en vivo)"},
        {"Buscar", "\u201CBusc\u00E1 Luck Ra\u201D escribe en el buscador y busca. \u201CEscrib\u00ED hola\u201D solo escribe. \u201CBorr\u00E1 el texto\u201D"},
        {"Moverse", "\u201CAndá abajo\u201D \u00B7 \u201CDos a la derecha\u201D \u00B7 \u201CArriba a la izquierda\u201D \u00B7 \u201CEse\u201D o \u201CAbrilo\u201D para abrir lo seleccionado"},
        {"N\u00FAmeros", "\u201CMostrá los números\u201D y despu\u00E9s \u201Cel 3\u201D elige la opci\u00F3n 3. \u201COcultá los números\u201D"},
        {"Canales", "En Televisi\u00F3n en vivo: \u201CSub\u00ED\u201D \u00B7 \u201CBaj\u00E1\u201D \u00B7 \u201CPon\u00E9 el 9\u201D \u00B7 \u201CBusc\u00E1 el 15\u201D (usa el Bluetooth)"},
        {"Volumen", "\u201CSub\u00ED el volumen\u201D \u00B7 \u201CBaj\u00E1 el volumen\u201D \u00B7 \u201CM\u00E1s fuerte\u201D \u00B7 \u201CSilencio\u201D"},
        {"Video", "\u201CPausa\u201D \u00B7 \u201CSeguí\u201D \u00B7 \u201CAdelant\u00E1\u201D \u00B7 \u201CSac\u00E1 el video\u201D (volver) \u00B7 \u201CCerr\u00E1 la app\u201D (inicio)"},
        {"Seguridad", "Para comprar, alquilar o instalar la tele pregunta y vos respond\u00E9s \u201Cs\u00ED\u201D o \u201Cno\u201D"},
        {"Varias \u00F3rdenes juntas", "\u201CAbr\u00ED YouTube y busc\u00E1 Luck Ra\u201D: se hace una por una mientras habl\u00E1s"},
    };

    PantallaAyuda(MainActivity a) {
        super(a);
        setOrientation(VERTICAL);
        addView(Barra.crear(a, "C\u00F3mo hablarle"), new LayoutParams(Tema.MATCH, Tema.WRAP));
        ScrollView scroll = new ScrollView(a);
        LinearLayout caja = new LinearLayout(a);
        caja.setOrientation(VERTICAL);
        caja.setPadding(Tema.dp(a, 16), Tema.dp(a, 4), Tema.dp(a, 16), Tema.dp(a, 24));
        for (String[] s : SECCIONES) {
            LinearLayout t = new LinearLayout(a);
            t.setOrientation(VERTICAL);
            t.setBackground(Tema.tarjeta(a));
            t.setPadding(Tema.dp(a, 18), Tema.dp(a, 12), Tema.dp(a, 18), Tema.dp(a, 12));
            t.addView(Tema.texto(a, s[0], 15, Tema.PRINCIPAL, true));
            TextView d = Tema.texto(a, s[1], 14.5f, Tema.TEXTO, false);
            d.setPadding(0, Tema.dp(a, 4), 0, 0);
            t.addView(d);
            LayoutParams p = new LayoutParams(Tema.MATCH, Tema.WRAP);
            p.topMargin = Tema.dp(a, 10);
            caja.addView(t, p);
        }
        scroll.addView(caja, new ScrollView.LayoutParams(Tema.MATCH, Tema.WRAP));
        addView(scroll, new LayoutParams(Tema.MATCH, 0, 1));
    }
}
