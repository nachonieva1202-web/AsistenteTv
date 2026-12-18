package com.asistentetv.celu;

import java.text.Normalizer;

/** Traduce caracteres a teclas HID segun la distribucion que use la TV. Sin dependencias de Android. */
public final class KeyMapper {
    public static final int US = 0;      // distribucion estandar de Android
    public static final int LATAM = 1;   // Espanol (Latinoamerica)
    public static final int SPAIN = 2;   // Espanol (Espana)

    static final int SHIFT = 0x02;
    static final int ALTGR = 0x40;
    static final int SPACE = 0x2C;

    private KeyMapper() {}

    /** Devuelve pulsaciones {modificador, tecla}, o null si el caracter no se puede escribir. */
    public static int[][] map(char c, int layout) {
        if (c == '\u201C' || c == '\u201D') c = '"';
        if (c == '\u2018' || c == '\u2019') c = '\'';
        if (c >= 'a' && c <= 'z') return one(0, 0x04 + c - 'a');
        if (c >= 'A' && c <= 'Z') return one(SHIFT, 0x04 + c - 'A');
        if (c >= '1' && c <= '9') return one(0, 0x1E + c - '1');
        if (c == '0') return one(0, 0x27);
        if (c == ' ') return one(0, SPACE);
        if (c == '\n') return one(0, 0x28);
        if (c == '\t') return one(0, 0x2B);
        if (layout == US) return us(c);
        return layout == LATAM ? latam(c) : spain(c);
    }

    private static int[][] us(char c) {
        String shiftDigits = "!@#$%^&*()";
        int i = shiftDigits.indexOf(c);
        if (i >= 0) return one(SHIFT, 0x1E + i);
        // Misma tecla sin y con Shift
        String plain = "-=[]\\;'`,./";
        String shifted = "_+{}|:\"~<>?";
        int[] keys = {0x2D, 0x2E, 0x2F, 0x30, 0x31, 0x33, 0x34, 0x35, 0x36, 0x37, 0x38};
        if ((i = plain.indexOf(c)) >= 0) return one(0, keys[i]);
        if ((i = shifted.indexOf(c)) >= 0) return one(SHIFT, keys[i]);
        // Android: Alt+E = tilde, Alt+N = virgulilla, Alt+U = dieresis
        String d = Normalizer.normalize(String.valueOf(c), Normalizer.Form.NFD);
        if (d.length() == 2) {
            int dead;
            switch (d.charAt(1)) {
                case '\u0301': dead = 0x08; break;
                case '\u0303': dead = 0x11; break;
                case '\u0308': dead = 0x18; break;
                default: return null;
            }
            int[][] base = map(d.charAt(0), US);
            return base == null ? null : new int[][]{{ALTGR, dead}, base[0]};
        }
        return null;
    }

    private static int[][] latam(char c) {
        switch (c) {
            case '\'': return one(0, 0x2D);
            case '?': return one(SHIFT, 0x2D);
            case '\\': return one(ALTGR, 0x2D);
            case '\u00BF': return one(0, 0x2E);          // signo de apertura ?
            case '\u00A1': return one(SHIFT, 0x2E);      // signo de apertura !
            case '+': return one(0, 0x30);
            case '*': return one(SHIFT, 0x30);
            case '~': return one(ALTGR, 0x30);
            case '\u00F1': return one(0, 0x33);
            case '\u00D1': return one(SHIFT, 0x33);
            case '{': return one(0, 0x34);
            case '[': return one(SHIFT, 0x34);
            case '^': return one(ALTGR, 0x34);
            case '}': return one(0, 0x31);
            case ']': return one(SHIFT, 0x31);
            case '`': return one(ALTGR, 0x31);
            case '|': return one(0, 0x35);
            case '\u00B0': return one(SHIFT, 0x35);
            case '\u00AC': return one(ALTGR, 0x35);
            case '@': return one(ALTGR, 0x14);
            default: return common(c, 0x2F, 0, SHIFT);
        }
    }

    private static int[][] spain(char c) {
        switch (c) {
            case '|': return one(ALTGR, 0x1E);
            case '@': return one(ALTGR, 0x1F);
            case '#': return one(ALTGR, 0x20);
            case '~': return one(ALTGR, 0x21);
            case '\u00AC': return one(ALTGR, 0x23);
            case '\u00B7': return one(SHIFT, 0x20);
            case '\u20AC': return one(ALTGR, 0x08);
            case '\u00BA': return one(0, 0x35);
            case '\u00AA': return one(SHIFT, 0x35);
            case '\\': return one(ALTGR, 0x35);
            case '\'': return one(0, 0x2D);
            case '?': return one(SHIFT, 0x2D);
            case '\u00A1': return one(0, 0x2E);
            case '\u00BF': return one(SHIFT, 0x2E);
            case '`': return new int[][]{{0, 0x2F}, {0, SPACE}};
            case '^': return new int[][]{{SHIFT, 0x2F}, {0, SPACE}};
            case '[': return one(ALTGR, 0x2F);
            case '+': return one(0, 0x30);
            case '*': return one(SHIFT, 0x30);
            case ']': return one(ALTGR, 0x30);
            case '\u00F1': return one(0, 0x33);
            case '\u00D1': return one(SHIFT, 0x33);
            case '{': return one(ALTGR, 0x34);
            case '\u00E7': return one(0, 0x31);
            case '\u00C7': return one(SHIFT, 0x31);
            case '}': return one(ALTGR, 0x31);
            default: return common(c, 0x34, 0, SHIFT);
        }
    }

    /** Teclas iguales en las dos distribuciones en espanol, incluidas las vocales con tilde. */
    private static int[][] common(char c, int deadKey, int acuteMod, int diaeresisMod) {
        String shiftDigits = "!\"#$%&/()=";
        int i = shiftDigits.indexOf(c);
        if (i >= 0) return one(SHIFT, 0x1E + i);
        switch (c) {
            case ',': return one(0, 0x36);
            case ';': return one(SHIFT, 0x36);
            case '.': return one(0, 0x37);
            case ':': return one(SHIFT, 0x37);
            case '-': return one(0, 0x38);
            case '_': return one(SHIFT, 0x38);
            case '<': return one(0, 0x64);
            case '>': return one(SHIFT, 0x64);
            default: break;
        }
        String d = Normalizer.normalize(String.valueOf(c), Normalizer.Form.NFD);
        if (d.length() == 2 && "aeiouAEIOU".indexOf(d.charAt(0)) >= 0) {
            int[] base = map(d.charAt(0), US)[0];
            if (d.charAt(1) == '\u0301') return new int[][]{{acuteMod, deadKey}, base};
            if (d.charAt(1) == '\u0308') return new int[][]{{diaeresisMod, deadKey}, base};
        }
        return null;
    }

    private static int[][] one(int mod, int key) {
        return new int[][]{{mod, key}};
    }
}
