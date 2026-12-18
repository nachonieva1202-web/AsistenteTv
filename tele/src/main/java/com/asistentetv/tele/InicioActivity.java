package com.asistentetv.tele;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

/** Pantalla de inicio en la tele: estado del servicio, IP, codigo de emparejamiento y acceso a ajustes. */
public class InicioActivity extends Activity {

    private static final int PRINCIPAL = 0xFFA92E63, FONDO = 0xFFF8D3DD, TARJETA = 0xFFFDEFF3, TEXTO = 0xFF4A1230;

    private final Handler main = new Handler(Looper.getMainLooper());
    private TextView servicio, ip, codigo, autorizados;

    @Override protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        LinearLayout raiz = new LinearLayout(this);
        raiz.setOrientation(LinearLayout.VERTICAL);
        raiz.setGravity(Gravity.CENTER);
        raiz.setBackgroundColor(FONDO);
        raiz.setPadding(dp(48), dp(24), dp(48), dp(24));

        raiz.addView(texto("Asistente TV", 34, PRINCIPAL, true));
        servicio = texto("", 20, TEXTO, true);
        servicio.setPadding(0, dp(12), 0, dp(6));
        raiz.addView(servicio);

        LinearLayout tarjeta = new LinearLayout(this);
        tarjeta.setOrientation(LinearLayout.VERTICAL);
        tarjeta.setGravity(Gravity.CENTER);
        GradientDrawable fondo = new GradientDrawable();
        fondo.setColor(TARJETA);
        fondo.setCornerRadius(dp(28));
        tarjeta.setBackground(fondo);
        tarjeta.setPadding(dp(40), dp(20), dp(40), dp(20));
        tarjeta.addView(texto("C\u00F3digo para emparejar el celular", 18, TEXTO, false));
        codigo = texto("", 56, PRINCIPAL, true);
        tarjeta.addView(codigo);
        ip = texto("", 16, TEXTO, false);
        tarjeta.addView(ip);
        autorizados = texto("", 16, TEXTO, false);
        tarjeta.addView(autorizados);
        LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(-2, -2);
        tp.topMargin = dp(12);
        raiz.addView(tarjeta, tp);

        TextView ajustes = boton("Abrir ajustes de accesibilidad", new View.OnClickListener() {
            @Override public void onClick(View v) { abrirAjustes(); }
        });
        LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(-2, dp(52));
        bp.topMargin = dp(16);
        raiz.addView(ajustes, bp);

        TextView olvidar = boton("Olvidar los celulares emparejados", new View.OnClickListener() {
            @Override public void onClick(View v) {
                Emparejamiento.olvidarTodos(InicioActivity.this);
                refrescar();
            }
        });
        LinearLayout.LayoutParams op = new LinearLayout.LayoutParams(-2, dp(52));
        op.topMargin = dp(10);
        raiz.addView(olvidar, op);

        setContentView(raiz);
        ajustes.requestFocus();
    }

    @Override protected void onResume() {
        super.onResume();
        refrescar();
    }

    @Override protected void onPause() {
        main.removeCallbacksAndMessages(null);
        super.onPause();
    }

    private void refrescar() {
        boolean activo = servicioActivo();
        servicio.setText(activo ? "Servicio activo \u2714" : "Falta activar el servicio de accesibilidad");
        servicio.setTextColor(activo ? 0xFF2E7D32 : 0xFFB3261E);
        codigo.setText(Emparejamiento.codigo(this));
        String direccion = Red.ip();
        ip.setText(direccion.isEmpty() ? "Sin conexi\u00F3n WiFi" : "IP de la tele: " + direccion);
        int n = Emparejamiento.celularesAutorizados(this);
        autorizados.setText(n == 0 ? "Ning\u00FAn celular emparejado todav\u00EDa" : "Celulares emparejados: " + n);
        main.removeCallbacksAndMessages(null);
        main.postDelayed(new Runnable() {
            @Override public void run() { refrescar(); }
        }, 2000);
    }

    private boolean servicioActivo() {
        String lista = Settings.Secure.getString(getContentResolver(), Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
        return lista != null && lista.contains(getPackageName() + "/");
    }

    private void abrirAjustes() {
        String[] acciones = {Settings.ACTION_ACCESSIBILITY_SETTINGS, "com.android.settings.ACCESSIBILITY_SETTINGS"};
        for (String a : acciones) {
            try {
                startActivity(new Intent(a));
                return;
            } catch (RuntimeException e) {
                // se prueba con la siguiente
            }
        }
        Toast.makeText(this, "Abr\u00ED Ajustes > Accesibilidad > Asistente TV y activalo", Toast.LENGTH_LONG).show();
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }

    private TextView texto(String s, int sp, int color, boolean negrita) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(sp);
        t.setTextColor(color);
        t.setGravity(Gravity.CENTER);
        if (negrita) t.setTypeface(Typeface.DEFAULT_BOLD);
        return t;
    }

    private TextView boton(String s, View.OnClickListener al) {
        final TextView b = texto(s, 18, Color.WHITE, true);
        b.setPadding(dp(32), 0, dp(32), 0);
        b.setFocusable(true);
        b.setClickable(true);
        b.setOnClickListener(al);
        final GradientDrawable normal = new GradientDrawable();
        normal.setColor(PRINCIPAL);
        normal.setCornerRadius(dp(26));
        final GradientDrawable enfocado = new GradientDrawable();
        enfocado.setColor(0xFFE96A8E);
        enfocado.setCornerRadius(dp(26));
        enfocado.setStroke(dp(4), Color.WHITE);
        b.setBackground(normal);
        b.setOnFocusChangeListener(new View.OnFocusChangeListener() {
            @Override public void onFocusChange(View v, boolean tiene) { b.setBackground(tiene ? enfocado : normal); }
        });
        return b;
    }
}
