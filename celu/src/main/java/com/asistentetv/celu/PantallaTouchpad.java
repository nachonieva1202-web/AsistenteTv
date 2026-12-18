package com.asistentetv.celu;

import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.asistentetv.nucleo.Comando;

/** Touchpad estilo MacBook o flechas con OK, mas los botones rapidos. */
class PantallaTouchpad extends LinearLayout {

    private static final int T_ENTER = 0x28, T_DER = 0x4F, T_IZQ = 0x50, T_ABA = 0x51, T_ARR = 0x52;

    private final MainActivity a;
    private float movX, movY, scrollX, scrollY;

    PantallaTouchpad(final MainActivity a) {
        super(a);
        this.a = a;
        setOrientation(VERTICAL);

        LinearLayout barra = Barra.crear(a, a.prefs.modoFlechas() ? "Flechas y OK" : "Touchpad");
        TextView cambiar = Tema.texto(a, a.prefs.modoFlechas() ? "Touchpad" : "Flechas", 14, Tema.BLANCO, true);
        cambiar.setPadding(Tema.dp(a, 16), Tema.dp(a, 8), Tema.dp(a, 16), Tema.dp(a, 8));
        cambiar.setBackground(Tema.redondo(a, Tema.PRINCIPAL, 20));
        cambiar.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                a.prefs.modoFlechas(!a.prefs.modoFlechas());
                a.ir(MainActivity.PANTALLA_TOUCHPAD);
            }
        });
        barra.addView(cambiar, new LinearLayout.LayoutParams(Tema.WRAP, Tema.WRAP));
        addView(barra, new LayoutParams(Tema.MATCH, Tema.WRAP));

        View zona;
        if (a.prefs.modoFlechas()) {
            zona = new VistaFlechas(a, new VistaFlechas.Oyente() {
                @Override public void alTocar(int boton) {
                    a.vibrar(12);
                    a.hid.tapKey(0, boton == VistaFlechas.ARRIBA ? T_ARR : boton == VistaFlechas.ABAJO ? T_ABA
                            : boton == VistaFlechas.DERECHA ? T_DER : boton == VistaFlechas.IZQUIERDA ? T_IZQ : T_ENTER);
                }
            });
        } else {
            zona = new VistaTouchpad(a, new VistaTouchpad.Gestures() {
                @Override public void onMove(float dx, float dy) {
                    float k = 1.6f * a.prefs.sensibilidad();
                    movX += dx * k;
                    movY += dy * k;
                    int x = (int) movX, y = (int) movY;
                    movX -= x;
                    movY -= y;
                    if (x != 0 || y != 0) a.hid.move(x, y);
                }
                @Override public void onScroll(float dx, float dy) {
                    float k = 1f / 24f;
                    scrollY += dy * k;
                    scrollX -= dx * k;
                    int rueda = (int) scrollY, lado = (int) scrollX;
                    scrollY -= rueda;
                    scrollX -= lado;
                    if (rueda != 0 || lado != 0) a.hid.scroll(rueda, lado);
                }
                @Override public void onClick() {
                    a.vibrar(20);
                    a.hid.click(HidController.BUTTON_LEFT);
                }
                @Override public void onRightClick() {
                    a.vibrar(20);
                    a.hid.click(HidController.BUTTON_RIGHT);
                }
                @Override public void onDrag(boolean activo) {
                    if (activo) a.vibrar(20);
                    a.hid.button(HidController.BUTTON_LEFT, activo);
                }
                @Override public void onSwipeStep(int direccion) {
                    a.vibrar(10);
                    a.hid.tapKey(0, direccion > 0 ? T_DER : T_IZQ);
                }
                @Override public void onThreeTap() {
                    a.vibrar(20);
                    a.hid.tapKey(0, T_ENTER);
                }
            });
        }
        LayoutParams zp = new LayoutParams(Tema.MATCH, 0, 1);
        zp.setMargins(Tema.dp(a, 12), Tema.dp(a, 4), Tema.dp(a, 12), Tema.dp(a, 8));
        addView(zona, zp);

        if (a.prefs.botonesRapidos()) addView(rapidos(), new LayoutParams(Tema.MATCH, Tema.WRAP));
        else addView(new View(a), new LayoutParams(Tema.MATCH, Tema.dp(a, 16)));
    }

    private LinearLayout rapidos() {
        LinearLayout fila = new LinearLayout(a);
        fila.setOrientation(HORIZONTAL);
        fila.setGravity(Gravity.CENTER);
        fila.setPadding(Tema.dp(a, 8), 0, Tema.dp(a, 8), Tema.dp(a, 18));
        fila.addView(boton("Atr\u00E1s", Comando.Tipo.ATRAS), pesos());
        fila.addView(boton("Inicio", Comando.Tipo.INICIO), pesos());
        fila.addView(boton("Pausa", Comando.Tipo.MEDIA_PAUSA), pesos());
        fila.addView(boton("Vol \u2212", Comando.Tipo.VOLUMEN_BAJAR), pesos());
        fila.addView(boton("Vol +", Comando.Tipo.VOLUMEN_SUBIR), pesos());
        return fila;
    }

    private LayoutParams pesos() {
        LayoutParams p = new LayoutParams(0, Tema.dp(a, 48), 1);
        p.setMargins(Tema.dp(a, 4), 0, Tema.dp(a, 4), 0);
        return p;
    }

    private TextView boton(String texto, final Comando.Tipo tipo) {
        TextView b = Tema.texto(a, texto, 13, Tema.PRINCIPAL, true);
        b.setGravity(Gravity.CENTER);
        b.setBackground(Tema.redondo(a, Tema.TARJETA, 24));
        b.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                a.vibrar(15);
                a.ejecutor.ejecutar(Comando.de(tipo));
            }
        });
        return b;
    }
}
