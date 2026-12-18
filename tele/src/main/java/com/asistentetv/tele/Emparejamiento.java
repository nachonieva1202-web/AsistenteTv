package com.asistentetv.tele;

import android.content.Context;
import android.content.SharedPreferences;

import java.security.SecureRandom;
import java.util.HashSet;
import java.util.Set;

/** Codigo de 4 digitos que se muestra en la tele y los celulares ya autorizados. */
final class Emparejamiento {
    private Emparejamiento() {}

    private static final SecureRandom AZAR = new SecureRandom();
    private static final int MAX_INTENTOS = 5;
    private static int intentos;

    private static SharedPreferences sp(Context c) {
        return c.getApplicationContext().getSharedPreferences("emparejamiento", Context.MODE_PRIVATE);
    }

    static synchronized String codigo(Context c) {
        String cod = sp(c).getString("codigo", "");
        if (cod.length() != 4) cod = renovar(c);
        return cod;
    }

    static synchronized String renovar(Context c) {
        String cod = String.format(java.util.Locale.US, "%04d", AZAR.nextInt(10000));
        sp(c).edit().putString("codigo", cod).apply();
        intentos = 0;
        return cod;
    }

    /** Devuelve un token nuevo si el codigo es correcto; null si no. Tras varios errores cambia el codigo. */
    static synchronized String probar(Context c, String intento) {
        if (intento != null && intento.trim().equals(codigo(c))) {
            String token = nuevoToken();
            Set<String> tokens = new HashSet<String>(sp(c).getStringSet("tokens", new HashSet<String>()));
            tokens.add(token);
            sp(c).edit().putStringSet("tokens", tokens).apply();
            renovar(c);
            return token;
        }
        if (++intentos >= MAX_INTENTOS) renovar(c);
        return null;
    }

    static synchronized boolean tokenValido(Context c, String token) {
        if (token == null || token.isEmpty()) return false;
        return sp(c).getStringSet("tokens", new HashSet<String>()).contains(token);
    }

    static synchronized int celularesAutorizados(Context c) {
        return sp(c).getStringSet("tokens", new HashSet<String>()).size();
    }

    static synchronized void olvidarTodos(Context c) {
        sp(c).edit().remove("tokens").apply();
        renovar(c);
    }

    private static String nuevoToken() {
        byte[] b = new byte[16];
        AZAR.nextBytes(b);
        StringBuilder sb = new StringBuilder();
        for (byte x : b) sb.append(String.format("%02x", x));
        return sb.toString();
    }
}
