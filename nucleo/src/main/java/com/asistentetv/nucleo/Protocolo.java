package com.asistentetv.nucleo;

/**
 * Mensajes entre el celu y la tele. Una linea de texto por mensaje, campos separados por tabulador.
 * Va por una conexion TCP en la red de casa. No lleva JSON para no depender de nada.
 */
public final class Protocolo {
    private Protocolo() {}

    public static final int PUERTO_TCP = 8765;
    public static final int PUERTO_UDP = 8766;

    /** El celu pregunta por UDP quien es una tele con el asistente; la tele responde con su nombre y puerto. */
    public static final String BUSCAR_TELE = "ASISTENTETV?";
    public static final String RESPUESTA_TELE = "ASISTENTETV!";

    // Celu -> tele
    public static final String HOLA = "HOLA";             // HOLA <token> <nombre del celu>
    public static final String CODIGO = "CODIGO";         // CODIGO <numero que muestra la tele>
    public static final String CMD = "CMD";               // CMD <comando codificado>
    public static final String ESCUCHANDO = "ESCUCHANDO"; // ESCUCHANDO 1|0
    public static final String TEXTO = "TEXTO";           // TEXTO <lo que se va entendiendo>
    public static final String PING = "PING";

    // Tele -> celu
    public static final String OK = "OK";
    public static final String PEDIR_CODIGO = "PEDIR_CODIGO";
    public static final String EMPAREJADO = "EMPAREJADO"; // EMPAREJADO <token>
    public static final String CODIGO_MAL = "CODIGO_MAL";
    public static final String RESULTADO = "RESULTADO";   // RESULTADO ok|error <mensaje>
    public static final String ESTADO = "ESTADO";         // ESTADO <en vivo 1|0> <numeros visibles 1|0>
    public static final String PREGUNTA = "PREGUNTA";     // PREGUNTA <texto>: la tele espera si o no
    public static final String PONG = "PONG";

    private static final String SEP = "\t";

    /** Une los campos en una linea, sin saltos de linea ni tabuladores dentro de cada campo. */
    public static String linea(String tipo, String... campos) {
        StringBuilder sb = new StringBuilder(tipo);
        for (String c : campos) sb.append(SEP).append(limpiar(c));
        return sb.toString();
    }

    public static String[] partir(String linea) { return linea.split(SEP, -1); }

    static String limpiar(String s) {
        if (s == null) return "";
        return s.replace('\t', ' ').replace('\n', ' ').replace('\r', ' ');
    }

    /** Campos del comando (sin el tipo de mensaje). */
    public static String[] campos(Comando c) {
        return new String[]{c.tipo.name(), c.texto, String.valueOf(c.numero), String.valueOf(c.cantidad),
                c.bandera ? "1" : "0"};
    }

    public static String codificar(Comando c) { return linea(CMD, campos(c)); }

    /** Lee un comando desde los campos de un mensaje CMD (empezando en el indice 1). Devuelve null si no es valido. */
    public static Comando decodificar(String[] f) {
        if (f.length < 6 || !CMD.equals(f[0])) return null;
        try {
            Comando.Tipo t = Comando.Tipo.valueOf(f[1]);
            return new Comando(t, f[2], Integer.parseInt(f[3]), Integer.parseInt(f[4]), "1".equals(f[5]));
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
