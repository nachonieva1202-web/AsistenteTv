package com.asistentetv.celu;

import android.app.AlertDialog;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.content.DialogInterface;
import android.content.Intent;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.asistentetv.nucleo.Protocolo;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/** Conexion con la tele: WiFi (app de la tele) y Bluetooth (teclas reales, canales, volumen). */
class PantallaConexion extends LinearLayout implements HidController.Listener {

    private final MainActivity a;
    private final TextView estadoWifi;
    private final TextView estadoBt;

    PantallaConexion(final MainActivity a) {
        super(a);
        this.a = a;
        setOrientation(VERTICAL);
        addView(Barra.crear(a, "Conexi\u00F3n"), new LayoutParams(Tema.MATCH, Tema.WRAP));

        ScrollView scroll = new ScrollView(a);
        LinearLayout caja = new LinearLayout(a);
        caja.setOrientation(VERTICAL);
        caja.setPadding(Tema.dp(a, 16), Tema.dp(a, 4), Tema.dp(a, 16), Tema.dp(a, 24));
        scroll.addView(caja, new ScrollView.LayoutParams(Tema.MATCH, Tema.WRAP));
        addView(scroll, new LayoutParams(Tema.MATCH, 0, 1));

        // ---- WiFi ----
        LinearLayout wifi = tarjeta(caja);
        wifi.addView(Tema.texto(a, "Tele por WiFi", 17, Tema.PRINCIPAL, true));
        wifi.addView(Tema.texto(a, "Abrir apps, buscar, escribir y elegir con n\u00FAmeros. "
                + "La tele y el celu tienen que estar en el mismo WiFi.", 13, Tema.conAlfa(Tema.TEXTO, 190), false));
        estadoWifi = Tema.texto(a, a.enlace.estado(), 15, Tema.TEXTO, true);
        estadoWifi.setPadding(0, Tema.dp(a, 10), 0, Tema.dp(a, 6));
        wifi.addView(estadoWifi);

        final EditText codigo = campo("C\u00F3digo de 4 d\u00EDgitos", InputType.TYPE_CLASS_NUMBER);
        wifi.addView(codigo, new LayoutParams(Tema.MATCH, Tema.dp(a, 48)));
        wifi.addView(boton("Emparejar con el c\u00F3digo", new OnClickListener() {
            @Override public void onClick(View v) {
                String c = codigo.getText().toString().trim();
                if (c.length() < 4) {
                    a.aviso("Escrib\u00ED los 4 d\u00EDgitos que muestra la tele");
                    return;
                }
                a.enlace.enviar(Protocolo.linea(Protocolo.CODIGO, c));
            }
        }), botonParams());

        final EditText ip = campo("IP de la tele (solo si no la encuentra)", InputType.TYPE_CLASS_PHONE);
        ip.setText(a.prefs.hostTele());
        wifi.addView(ip, topParams(14));
        wifi.addView(boton("Usar esta IP", new OnClickListener() {
            @Override public void onClick(View v) {
                a.enlace.usarIp(ip.getText().toString());
                a.aviso("Conectando\u2026");
            }
        }), botonParams());
        wifi.addView(boton("Buscar la tele de nuevo", new OnClickListener() {
            @Override public void onClick(View v) {
                a.enlace.olvidarTele();
                ip.setText("");
                a.aviso("Buscando\u2026");
            }
        }), botonParams());

        // ---- Bluetooth ----
        LinearLayout bt = tarjeta(caja);
        bt.addView(Tema.texto(a, "Bluetooth", 17, Tema.PRINCIPAL, true));
        bt.addView(Tema.texto(a, "Flechas, OK, volumen, canales, touchpad y bot\u00F3n atr\u00E1s. "
                + "Para cambiar de canal en Televisi\u00F3n en vivo hace falta.", 13, Tema.conAlfa(Tema.TEXTO, 190), false));
        estadoBt = Tema.texto(a, a.hid.statusText(), 15, Tema.TEXTO, true);
        estadoBt.setPadding(0, Tema.dp(a, 10), 0, Tema.dp(a, 6));
        bt.addView(estadoBt);
        bt.addView(boton("Vincular una tele nueva", new OnClickListener() {
            @Override public void onClick(View v) { a.vincularNueva(); }
        }), botonParams());
        bt.addView(boton("Elegir una tele ya vinculada", new OnClickListener() {
            @Override public void onClick(View v) { elegirVinculada(); }
        }), botonParams());
        bt.addView(boton("Reconectar", new OnClickListener() {
            @Override public void onClick(View v) {
                a.prefs.wanted(true);
                a.hid.want();
                a.hid.start();
                HidService.start(a);
            }
        }), botonParams());
        bt.addView(boton("Desconectar", new OnClickListener() {
            @Override public void onClick(View v) { a.hid.disconnect(); }
        }), botonParams());
    }

    @Override protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        a.hid.addListener(this);
    }

    @Override protected void onDetachedFromWindow() {
        a.hid.removeListener(this);
        super.onDetachedFromWindow();
    }

    @Override public void onStatus(String text, boolean connected) {
        estadoBt.setText(text);
    }

    void estadoWifi(String s) { estadoWifi.setText(s); }

    private void elegirVinculada() {
        BluetoothAdapter adaptador = a.hid.adapter();
        if (adaptador == null || !adaptador.isEnabled()) {
            a.aviso("Prend\u00E9 el Bluetooth primero");
            return;
        }
        Set<BluetoothDevice> set;
        try {
            set = adaptador.getBondedDevices();
        } catch (SecurityException e) {
            a.aviso("Falta el permiso de dispositivos cercanos");
            return;
        }
        final List<BluetoothDevice> lista = new ArrayList<BluetoothDevice>(set);
        if (lista.isEmpty()) {
            a.aviso("No hay dispositivos vinculados. Us\u00E1 \u201CVincular una tele nueva\u201D");
            return;
        }
        String[] nombres = new String[lista.size()];
        for (int i = 0; i < nombres.length; i++) nombres[i] = HidController.name(lista.get(i));
        new AlertDialog.Builder(a)
                .setTitle("\u00BFA qu\u00E9 tele te conect\u00E1s?")
                .setItems(nombres, new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int cual) {
                        a.hid.connect(lista.get(cual));
                        HidService.start(a);
                    }
                })
                .setNegativeButton("Cancelar", null)
                .show();
    }

    private LinearLayout tarjeta(LinearLayout padre) {
        LinearLayout t = new LinearLayout(a);
        t.setOrientation(VERTICAL);
        t.setBackground(Tema.tarjeta(a));
        t.setPadding(Tema.dp(a, 18), Tema.dp(a, 14), Tema.dp(a, 18), Tema.dp(a, 16));
        LayoutParams p = new LayoutParams(Tema.MATCH, Tema.WRAP);
        p.topMargin = Tema.dp(a, 10);
        padre.addView(t, p);
        return t;
    }

    private EditText campo(String pista, int tipo) {
        EditText e = new EditText(a);
        e.setHint(pista);
        e.setInputType(tipo);
        e.setSingleLine(true);
        e.setTextSize(15);
        e.setTextColor(Tema.TEXTO);
        e.setHintTextColor(Tema.conAlfa(Tema.TEXTO, 120));
        e.setBackground(Tema.redondo(a, Tema.FONDO, 14));
        e.setPadding(Tema.dp(a, 14), 0, Tema.dp(a, 14), 0);
        return e;
    }

    private TextView boton(String texto, OnClickListener al) {
        TextView b = Tema.texto(a, texto, 15, Tema.BLANCO, true);
        b.setGravity(Gravity.CENTER);
        b.setBackground(Tema.redondo(a, Tema.PRINCIPAL, 24));
        b.setOnClickListener(al);
        return b;
    }

    private LayoutParams botonParams() {
        LayoutParams p = new LayoutParams(Tema.MATCH, Tema.dp(a, 46));
        p.topMargin = Tema.dp(a, 8);
        return p;
    }

    private LayoutParams topParams(int dp) {
        LayoutParams p = new LayoutParams(Tema.MATCH, Tema.dp(a, 48));
        p.topMargin = Tema.dp(a, dp);
        return p;
    }
}
