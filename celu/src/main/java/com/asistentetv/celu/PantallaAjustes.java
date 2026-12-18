package com.asistentetv.celu;

import android.view.Gravity;
import android.view.View;
import android.widget.CompoundButton;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;

/** Ajustes del touchpad: modo, sensibilidad, vibracion y botones rapidos. */
class PantallaAjustes extends LinearLayout {

    PantallaAjustes(final MainActivity a) {
        super(a);
        setOrientation(VERTICAL);
        addView(Barra.crear(a, "Ajustes del touchpad"), new LayoutParams(Tema.MATCH, Tema.WRAP));

        ScrollView scroll = new ScrollView(a);
        LinearLayout caja = new LinearLayout(a);
        caja.setOrientation(VERTICAL);
        caja.setPadding(Tema.dp(a, 16), Tema.dp(a, 4), Tema.dp(a, 16), Tema.dp(a, 24));
        scroll.addView(caja, new ScrollView.LayoutParams(Tema.MATCH, Tema.WRAP));
        addView(scroll, new LayoutParams(Tema.MATCH, 0, 1));

        // Modo
        LinearLayout modo = tarjeta(a, caja);
        modo.addView(Tema.texto(a, "Modo", 13, Tema.conAlfa(Tema.TEXTO, 170), true));
        final TextView pad = opcion(a, "Touchpad", !a.prefs.modoFlechas());
        final TextView flechas = opcion(a, "Flechas y OK", a.prefs.modoFlechas());
        pad.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                a.prefs.modoFlechas(false);
                marcar(pad, true);
                marcar(flechas, false);
            }
        });
        flechas.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                a.prefs.modoFlechas(true);
                marcar(pad, false);
                marcar(flechas, true);
            }
        });
        LinearLayout opciones = new LinearLayout(a);
        opciones.setOrientation(HORIZONTAL);
        LayoutParams p1 = new LayoutParams(0, Tema.dp(a, 44), 1);
        p1.setMargins(0, Tema.dp(a, 8), Tema.dp(a, 4), 0);
        LayoutParams p2 = new LayoutParams(0, Tema.dp(a, 44), 1);
        p2.setMargins(Tema.dp(a, 4), Tema.dp(a, 8), 0, 0);
        opciones.addView(pad, p1);
        opciones.addView(flechas, p2);
        modo.addView(opciones, new LayoutParams(Tema.MATCH, Tema.WRAP));

        // Sensibilidad
        LinearLayout sens = tarjeta(a, caja);
        sens.addView(Tema.texto(a, "Sensibilidad del cursor", 16, Tema.TEXTO, false));
        final TextView valor = Tema.texto(a, "", 13, Tema.conAlfa(Tema.TEXTO, 170), false);
        sens.addView(valor);
        SeekBar barra = new SeekBar(a);
        barra.setMax(20); // 0.5x a 2.5x
        barra.setProgress(Math.round((a.prefs.sensibilidad() - 0.5f) * 10f));
        valor.setText(String.format(java.util.Locale.US, "%.1fx", a.prefs.sensibilidad()));
        barra.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar s, int progreso, boolean usuario) {
                float v = 0.5f + progreso / 10f;
                a.prefs.sensibilidad(v);
                valor.setText(String.format(java.util.Locale.US, "%.1fx", v));
            }
            @Override public void onStartTrackingTouch(SeekBar s) { }
            @Override public void onStopTrackingTouch(SeekBar s) { }
        });
        sens.addView(barra, new LayoutParams(Tema.MATCH, Tema.WRAP));

        // Interruptores
        LinearLayout otros = tarjeta(a, caja);
        otros.addView(interruptor(a, "Vibraci\u00F3n al tocar", a.prefs.vibracion(), new CompoundButton.OnCheckedChangeListener() {
            @Override public void onCheckedChanged(CompoundButton b, boolean si) { a.prefs.vibracion(si); }
        }));
        otros.addView(interruptor(a, "Botones r\u00E1pidos (atr\u00E1s, inicio, pausa, volumen)", a.prefs.botonesRapidos(),
                new CompoundButton.OnCheckedChangeListener() {
                    @Override public void onCheckedChanged(CompoundButton b, boolean si) { a.prefs.botonesRapidos(si); }
                }));

        TextView abrir = Tema.texto(a, "Abrir el touchpad", 16, Tema.BLANCO, true);
        abrir.setGravity(Gravity.CENTER);
        abrir.setBackground(Tema.redondo(a, Tema.PRINCIPAL, 26));
        abrir.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { a.ir(MainActivity.PANTALLA_TOUCHPAD); }
        });
        LayoutParams ap = new LayoutParams(Tema.MATCH, Tema.dp(a, 52));
        ap.topMargin = Tema.dp(a, 12);
        caja.addView(abrir, ap);
    }

    private static LinearLayout tarjeta(MainActivity a, LinearLayout padre) {
        LinearLayout t = new LinearLayout(a);
        t.setOrientation(VERTICAL);
        t.setBackground(Tema.tarjeta(a));
        t.setPadding(Tema.dp(a, 18), Tema.dp(a, 14), Tema.dp(a, 18), Tema.dp(a, 14));
        LayoutParams p = new LayoutParams(Tema.MATCH, Tema.WRAP);
        p.topMargin = Tema.dp(a, 10);
        padre.addView(t, p);
        return t;
    }

    private static TextView opcion(MainActivity a, String texto, boolean activa) {
        TextView t = Tema.texto(a, texto, 14, Tema.TEXTO, true);
        t.setGravity(Gravity.CENTER);
        marcar(t, activa);
        return t;
    }

    private static void marcar(TextView t, boolean activa) {
        t.setBackground(Tema.redondo(t.getContext(), activa ? Tema.PRINCIPAL : Tema.FONDO, 22));
        t.setTextColor(activa ? Tema.BLANCO : Tema.TEXTO);
    }

    private static View interruptor(MainActivity a, String texto, boolean valor, CompoundButton.OnCheckedChangeListener al) {
        Switch s = new Switch(a);
        s.setText(texto);
        s.setTextSize(15);
        s.setTextColor(Tema.TEXTO);
        s.setChecked(valor);
        s.setPadding(0, Tema.dp(a, 8), 0, Tema.dp(a, 8));
        s.setOnCheckedChangeListener(al);
        return s;
    }
}
