package com.asistentetv.nucleo;

import java.text.Normalizer;
import java.util.Locale;

/** Utilidades de texto en espanol: normalizar, comparar y leer numeros dichos. */
public final class Textos {
    private Textos() {}

    /** Minusculas, sin tildes ni signos. Los espacios se conservan una sola vez. */
    public static String normalizar(String s) {
        if (s == null) return "";
        String d = Normalizer.normalize(s, Normalizer.Form.NFD);
        StringBuilder sb = new StringBuilder(d.length());
        for (int i = 0; i < d.length(); i++) {
            char c = d.charAt(i);
            int tipo = Character.getType(c);
            if (tipo == Character.NON_SPACING_MARK) continue;
            if (Character.isLetterOrDigit(c)) sb.append(Character.toLowerCase(c));
            else sb.append(' ');
        }
        return sb.toString().trim().replaceAll("\\s+", " ");
    }

    /** Igual que normalizar pero sin ningun espacio ("You Tube" -> "youtube"). */
    public static String compacto(String s) { return normalizar(s).replace(" ", ""); }

    /** Distancia de edicion entre dos textos. */
    public static int distancia(String a, String b) {
        int[] prev = new int[b.length() + 1];
        int[] cur = new int[b.length() + 1];
        for (int j = 0; j <= b.length(); j++) prev[j] = j;
        for (int i = 1; i <= a.length(); i++) {
            cur[0] = i;
            for (int j = 1; j <= b.length(); j++) {
                int costo = a.charAt(i - 1) == b.charAt(j - 1) ? 0 : 1;
                cur[j] = Math.min(Math.min(cur[j - 1] + 1, prev[j] + 1), prev[j - 1] + costo);
            }
            int[] t = prev; prev = cur; cur = t;
        }
        return prev[b.length()];
    }

    private static final String[] UNIDADES = {
            "cero", "uno", "dos", "tres", "cuatro", "cinco", "seis", "siete", "ocho", "nueve", "diez",
            "once", "doce", "trece", "catorce", "quince", "dieciseis", "diecisiete", "dieciocho", "diecinueve", "veinte"};
    private static final String[] VEINTI = {
            "veintiuno", "veintidos", "veintitres", "veinticuatro", "veinticinco",
            "veintiseis", "veintisiete", "veintiocho", "veintinueve"};
    private static final String[] DECENAS = {
            "treinta", "cuarenta", "cincuenta", "sesenta", "setenta", "ochenta", "noventa"};

    /** Valor de una palabra suelta ("tres", "15", "veintiuno") o -1 si no es un numero. */
    public static int palabraANumero(String w) {
        if (w == null || w.isEmpty()) return -1;
        char c0 = w.charAt(0);
        if (c0 >= '0' && c0 <= '9') {
            if (w.length() > 4) return -1;
            for (int i = 0; i < w.length(); i++) {
                if (w.charAt(i) < '0' || w.charAt(i) > '9') return -1;
            }
            return Integer.parseInt(w);
        }
        if (w.equals("un") || w.equals("una")) return 1;
        if (w.equals("cien")) return 100;
        for (int i = 0; i < UNIDADES.length; i++) if (UNIDADES[i].equals(w)) return i;
        if (w.equals("veintiun")) return 21;
        for (int i = 0; i < VEINTI.length; i++) if (VEINTI[i].equals(w)) return 21 + i;
        for (int i = 0; i < DECENAS.length; i++) if (DECENAS[i].equals(w)) return 30 + i * 10;
        return -1;
    }

    /** Ordinales usados para elegir resultados: "el tercero" -> 3. */
    public static int ordinal(String w) {
        switch (w) {
            case "primero": case "primer": case "primera": return 1;
            case "segundo": case "segunda": return 2;
            case "tercero": case "tercer": case "tercera": return 3;
            case "cuarto": case "cuarta": return 4;
            case "quinto": case "quinta": return 5;
            case "sexto": case "sexta": return 6;
            case "septimo": case "septima": return 7;
            case "octavo": case "octava": return 8;
            case "noveno": case "novena": return 9;
            case "decimo": case "decima": return 10;
            default: return -1;
        }
    }

    /**
     * Lee un numero desde la posicion i (admite "treinta y cinco").
     * Devuelve {valor, palabrasUsadas} o null si ahi no hay un numero.
     */
    public static int[] leerNumero(String[] t, int i, int hasta) {
        if (i >= hasta) return null;
        int v = palabraANumero(t[i]);
        if (v < 0) return null;
        boolean decena = v >= 30 && v <= 90 && v % 10 == 0 && !Character.isDigit(t[i].charAt(0));
        if (decena && i + 2 < hasta && t[i + 1].equals("y")) {
            int u = palabraANumero(t[i + 2]);
            if (u >= 1 && u <= 9 && !Character.isDigit(t[i + 2].charAt(0))) return new int[]{v + u, 3};
        }
        return new int[]{v, 1};
    }

    public static String minusculas(String s) { return s.toLowerCase(Locale.ROOT); }
}
