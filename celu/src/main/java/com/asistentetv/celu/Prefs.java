package com.asistentetv.celu;

import android.content.Context;
import android.content.SharedPreferences;

/** Ajustes guardados en el celular. */
class Prefs {
    private final SharedPreferences p;

    Prefs(Context c) { p = c.getApplicationContext().getSharedPreferences("ajustes", Context.MODE_PRIVATE); }

    float sensibilidad() { return p.getFloat("sens", 1.0f); }
    void sensibilidad(float v) { p.edit().putFloat("sens", v).apply(); }

    boolean vibracion() { return p.getBoolean("vib", true); }
    void vibracion(boolean v) { p.edit().putBoolean("vib", v).apply(); }

    boolean botonesRapidos() { return p.getBoolean("rapidos", true); }
    void botonesRapidos(boolean v) { p.edit().putBoolean("rapidos", v).apply(); }

    /** true = solo flechas y OK; false = touchpad. */
    boolean modoFlechas() { return p.getBoolean("flechas", false); }
    void modoFlechas(boolean v) { p.edit().putBoolean("flechas", v).apply(); }

    boolean wanted() { return p.getBoolean("wanted", true); }
    void wanted(boolean v) { p.edit().putBoolean("wanted", v).apply(); }

    String lastDevice() { return p.getString("last", null); }
    void lastDevice(String v) { p.edit().putString("last", v).apply(); }

    // Conexion por WiFi con la app de la tele
    String hostTele() { return p.getString("host", ""); }
    void hostTele(String v) { p.edit().putString("host", v == null ? "" : v).apply(); }

    String tokenTele() { return p.getString("token", ""); }
    void tokenTele(String v) { p.edit().putString("token", v == null ? "" : v).apply(); }

    String nombreTele() { return p.getString("nombreTele", ""); }
    void nombreTele(String v) { p.edit().putString("nombreTele", v == null ? "" : v).apply(); }
}
