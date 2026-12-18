package com.asistentetv.nucleo;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Elige, entre las apps instaladas en la tele, la que la persona nombro. */
public final class CoincidenciaApps {
    private CoincidenciaApps() {}

    private static final int MINIMO = 50;

    /** Grupos de nombres que significan lo mismo. El primero de cada grupo es el que se busca en las etiquetas. */
    private static final String[][] GRUPOS = {
            {"envivo", "cable", "canales", "television", "tele", "latele", "tv", "latv", "tvenvivo", "teleenvivo",
                    "televisionenvivo", "antena", "tdt", "envivo"},
            {"configuracion", "ajustes", "configuraciones", "settings", "ajustesdelatele"},
            {"youtube", "yutub", "youtub", "iutub", "yutube", "yutuv"},
            {"playstore", "tienda", "tiendadeapps", "appstore", "googleplaystore"},
            {"primevideo", "prime", "amazon", "amazonprime", "primevideo"},
            {"hbomax", "hbo", "max", "hbomax"},
            {"disney", "disneyplus", "disney+"},
            {"downloader", "descargas", "descargador", "descargar"},
    };

    /** Indice de la etiqueta que mejor coincide, o -1 si ninguna se parece lo suficiente. */
    public static int mejor(String hablado, List<String> etiquetas) {
        String s = sinArticulos(hablado);
        if (s.isEmpty()) return -1;
        List<String> candidatos = new ArrayList<String>();
        candidatos.add(s);
        for (String[] g : GRUPOS) {
            if (Arrays.asList(g).contains(s)) {
                for (String x : g) if (!candidatos.contains(x)) candidatos.add(x);
                // El primero del grupo va antes: es la palabra que mejor identifica la etiqueta.
                candidatos.remove(g[0]);
                candidatos.add(1, g[0]);
            }
        }
        int mejorIdx = -1;
        int mejorPuntos = 0;
        for (int c = 0; c < candidatos.size(); c++) {
            for (int i = 0; i < etiquetas.size(); i++) {
                int p = puntos(candidatos.get(c), Textos.compacto(etiquetas.get(i)));
                if (c > 0 && p > 0) p -= 3; // un alias vale un poco menos que lo dicho tal cual
                if (p > mejorPuntos) {
                    mejorPuntos = p;
                    mejorIdx = i;
                }
            }
        }
        return mejorPuntos >= MINIMO ? mejorIdx : -1;
    }

    /** "los canales" -> "canales", "la app de Netflix" -> "netflix". Devuelve el texto sin espacios. */
    static String sinArticulos(String hablado) {
        String[] t = Textos.normalizar(hablado).split(" ");
        int i = 0;
        while (i < t.length - 1 && (t[i].equals("el") || t[i].equals("la") || t[i].equals("los") || t[i].equals("las")
                || t[i].equals("mi") || t[i].equals("mis") || t[i].equals("app") || t[i].equals("aplicacion")
                || t[i].equals("de") || t[i].equals("del"))) i++;
        StringBuilder sb = new StringBuilder();
        for (; i < t.length; i++) sb.append(t[i]);
        return sb.toString();
    }

    static int puntos(String s, String l) {
        if (l.isEmpty() || s.isEmpty()) return 0;
        if (s.equals(l)) return 100;
        int extra = Math.abs(l.length() - s.length());
        if (l.startsWith(s)) return 90 - Math.min(20, extra);
        if (l.contains(s) && s.length() >= 3) return 75 - Math.min(20, extra);
        if (s.contains(l) && l.length() >= 4) return 60;
        int d = Textos.distancia(s, l);
        double parecido = 1.0 - (double) d / Math.max(s.length(), l.length());
        if (parecido >= 0.72 && Math.min(s.length(), l.length()) >= 4) return (int) (50 + parecido * 10);
        return 0;
    }
}
