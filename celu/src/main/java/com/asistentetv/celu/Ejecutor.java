package com.asistentetv.celu;

import com.asistentetv.nucleo.Comando;
import com.asistentetv.nucleo.Protocolo;

/**
 * Decide por donde sale cada orden:
 *  - Bluetooth (el celu como teclado/mouse/control): teclas reales, canales, volumen, flechas.
 *  - WiFi (app de la tele): todo lo que necesita ver la pantalla (abrir apps, buscar, numeros, etc).
 */
class Ejecutor {

    interface Oyente {
        void aviso(String texto);
        void pregunta(String texto);   // la tele espera "si" o "no"; null = ya no espera
        void estadoTele();             // cambio el estado (en vivo / numeros)
    }

    // Codigos HID
    private static final int TECLA_DERECHA = 0x4F, TECLA_IZQUIERDA = 0x50, TECLA_ABAJO = 0x51, TECLA_ARRIBA = 0x52;
    private static final int TECLA_ENTER = 0x28;
    private static final int C_ATRAS = 0x224, C_INICIO = 0x223;
    private static final int C_VOL_MAS = 0xE9, C_VOL_MENOS = 0xEA, C_SILENCIO = 0xE2;
    private static final int C_PLAY = 0xB0, C_PAUSA = 0xB1, C_ADELANTAR = 0xB3, C_RETROCEDER = 0xB4;
    private static final int C_SIGUIENTE = 0xB5, C_ANTERIOR = 0xB6;
    private static final int C_CANAL_MAS = 0x9C, C_CANAL_MENOS = 0x9D;

    private final HidController hid;
    private final Enlace enlace;
    private final Oyente oyente;

    private volatile boolean enVivo;
    private volatile boolean numerosVisibles;

    Ejecutor(HidController hid, Enlace enlace, Oyente oyente) {
        this.hid = hid;
        this.enlace = enlace;
        this.oyente = oyente;
    }

    boolean enVivo() { return enVivo; }

    boolean numerosVisibles() { return numerosVisibles; }

    /** Mensaje que llega de la tele. */
    void alMensaje(String[] f) {
        String t = f[0];
        if (Protocolo.ESTADO.equals(t) && f.length >= 3) {
            enVivo = "1".equals(f[1]);
            numerosVisibles = "1".equals(f[2]);
            oyente.estadoTele();
        } else if (Protocolo.PREGUNTA.equals(t) && f.length >= 2) {
            oyente.pregunta(f[1]);
        } else if (Protocolo.RESULTADO.equals(t) && f.length >= 2) {
            if ("enter".equals(f[1])) {
                String motivo = f.length >= 3 ? f[2] : "";
                if (hid.isConnected()) {
                    hid.tapKey(0, TECLA_ENTER);
                } else if ("seleccionar".equals(motivo)) {
                    // Sin Bluetooth: la tele toca el elemento enfocado ella misma
                    enlace.enviar(Protocolo.codificar(new Comando(Comando.Tipo.SELECCIONAR, "", 0, 1, true)));
                    return;
                } else {
                    oyente.aviso("Para enviar la b\u00FAsqueda conect\u00E1 el Bluetooth");
                }
            } else if ("error".equals(f[1]) && f.length >= 3 && !f[2].isEmpty()) {
                oyente.aviso(f[2]);
            }
            oyente.pregunta(null);
        }
    }

    void escuchando(boolean si) {
        if (enlace.conectado()) enlace.enviar(Protocolo.linea(Protocolo.ESCUCHANDO, si ? "1" : "0"));
    }

    void texto(String texto) {
        if (enlace.conectado()) enlace.enviar(Protocolo.linea(Protocolo.TEXTO, texto));
    }

    void ejecutar(Comando c) {
        boolean bt = hid.isConnected();
        switch (c.tipo) {
            case NUMERO:
                if ("canal".equals(c.texto) || ("".equals(c.texto) && enVivo)) {
                    canal(c.numero);
                } else {
                    tele(Comando.conNumero(Comando.Tipo.ELEGIR_OPCION, c.numero));
                }
                return;
            case CANAL_NUMERO:
                canal(c.numero);
                return;
            case VERTICAL: {
                boolean arriba = "ARRIBA".equals(c.texto);
                if (enVivo) canalRelativo(arriba, c.cantidad);
                else flecha(c.texto, c.cantidad, c);
                return;
            }
            case CANAL_SUBIR:
                canalRelativo(true, c.cantidad);
                return;
            case CANAL_BAJAR:
                canalRelativo(false, c.cantidad);
                return;
            case MOVER:
                flecha(c.texto, c.cantidad, c);
                return;
            case SELECCIONAR:
                // Con la tele conectada ella revisa si es una accion delicada antes de abrir
                if (enlace.conectado()) tele(c);
                else if (bt) hid.tapKey(0, TECLA_ENTER);
                else oyente.aviso("La tele no est\u00E1 conectada");
                return;
            case ATRAS:
                if (bt) hid.tapConsumer(C_ATRAS, 1, 60); else tele(c);
                return;
            case INICIO:
                if (bt) hid.tapConsumer(C_INICIO, 1, 60); else tele(c);
                return;
            case VOLUMEN_SUBIR:
                if (bt) hid.tapConsumer(C_VOL_MAS, c.cantidad, 70); else tele(c);
                return;
            case VOLUMEN_BAJAR:
                if (bt) hid.tapConsumer(C_VOL_MENOS, c.cantidad, 70); else tele(c);
                return;
            case SILENCIO:
                if (bt) hid.tapConsumer(C_SILENCIO, 1, 60); else tele(c);
                return;
            case MEDIA_PLAY:
                if (bt) hid.tapConsumer(C_PLAY, 1, 60); else tele(c);
                return;
            case MEDIA_PAUSA:
                if (bt) hid.tapConsumer(C_PAUSA, 1, 60); else tele(c);
                return;
            case MEDIA_ADELANTAR:
                if (bt) hid.tapConsumer(C_ADELANTAR, 1, 60); else tele(c);
                return;
            case MEDIA_RETROCEDER:
                if (bt) hid.tapConsumer(C_RETROCEDER, 1, 60); else tele(c);
                return;
            case MEDIA_SIGUIENTE:
                if (bt) hid.tapConsumer(C_SIGUIENTE, 1, 60); else tele(c);
                return;
            case MEDIA_ANTERIOR:
                if (bt) hid.tapConsumer(C_ANTERIOR, 1, 60); else tele(c);
                return;
            default:
                tele(c); // abrir app, buscar, escribir, borrar, ir a, elegir opcion, numeros, confirmar, fijar volumen
        }
    }

    private void tele(Comando c) {
        if (!enlace.conectado()) {
            oyente.aviso("La tele no est\u00E1 conectada");
            return;
        }
        enlace.enviar(Protocolo.codificar(c));
    }

    private void flecha(String direccion, int cantidad, Comando original) {
        if (!hid.isConnected()) {
            // Sin Bluetooth se pide a la tele que mueva el foco ella misma
            tele(original.tipo == Comando.Tipo.VERTICAL
                    ? Comando.mover(direccion, cantidad) : original);
            return;
        }
        int tecla;
        if ("ARRIBA".equals(direccion)) tecla = TECLA_ARRIBA;
        else if ("ABAJO".equals(direccion)) tecla = TECLA_ABAJO;
        else if ("IZQUIERDA".equals(direccion)) tecla = TECLA_IZQUIERDA;
        else tecla = TECLA_DERECHA;
        int n = Math.max(1, Math.min(cantidad, 30));
        int[] teclas = new int[n];
        for (int i = 0; i < n; i++) teclas[i] = tecla;
        hid.tapKeys(teclas, 70);
    }

    private void canalRelativo(boolean arriba, int cantidad) {
        if (!hid.isConnected()) {
            oyente.aviso("Para cambiar de canal conect\u00E1 el Bluetooth");
            return;
        }
        hid.tapConsumer(arriba ? C_CANAL_MAS : C_CANAL_MENOS, Math.max(1, Math.min(cantidad, 20)), 250);
    }

    /** Marca los digitos y confirma con Enter, como hace el control remoto. */
    private void canal(int numero) {
        if (!hid.isConnected()) {
            oyente.aviso("Para poner un canal conect\u00E1 el Bluetooth");
            return;
        }
        String s = String.valueOf(Math.max(0, numero));
        int[] teclas = new int[s.length() + 1];
        for (int i = 0; i < s.length(); i++) {
            int d = s.charAt(i) - '0';
            teclas[i] = d == 0 ? 0x27 : 0x1E + d - 1;
        }
        teclas[s.length()] = TECLA_ENTER;
        hid.tapKeys(teclas, 140);
    }
}
