package com.asistentetv.nucleo;

/** Una orden ya entendida. Es lo que viaja del celu a la tele. */
public final class Comando {

    public enum Tipo {
        MOVER,            // texto = ARRIBA|ABAJO|IZQUIERDA|DERECHA, cantidad
        VERTICAL,         // "subi" / "baja" sueltos: texto = ARRIBA|ABAJO. Segun el contexto es canal o flecha
        SELECCIONAR,      // OK sobre lo que esta enfocado
        ATRAS,
        INICIO,
        ABRIR_APP,        // texto = nombre dicho de la app
        BUSCAR,           // texto = lo que se busca
        ESCRIBIR,         // texto = lo que se escribe (reemplaza lo que haya en el campo)
        BORRAR,           // vacia el campo de texto
        IR_A,             // texto = etiqueta visible en pantalla ("Aplicaciones")
        NUMERO,           // numero = N, texto = "" (segun contexto) | "canal" | "opcion"
        CANAL_NUMERO,     // numero = canal (ya resuelto por el celu)
        ELEGIR_OPCION,    // numero = opcion numerada en pantalla (ya resuelto por el celu)
        NUMEROS,          // bandera = mostrar (true) u ocultar (false) los numeros
        VOLUMEN_SUBIR,    // cantidad
        VOLUMEN_BAJAR,    // cantidad
        VOLUMEN_FIJAR,    // numero = porcentaje 0-100
        SILENCIO,
        MEDIA_PLAY,
        MEDIA_PAUSA,
        MEDIA_ADELANTAR,
        MEDIA_RETROCEDER,
        MEDIA_SIGUIENTE,
        MEDIA_ANTERIOR,
        CANAL_SUBIR,      // cantidad
        CANAL_BAJAR,      // cantidad
        CONFIRMAR         // bandera = true (si) / false (no)
    }

    public final Tipo tipo;
    public final String texto;
    public final int numero;
    public final int cantidad;
    public final boolean bandera;

    public Comando(Tipo tipo, String texto, int numero, int cantidad, boolean bandera) {
        this.tipo = tipo;
        this.texto = texto == null ? "" : texto;
        this.numero = numero;
        this.cantidad = cantidad < 1 ? 1 : cantidad;
        this.bandera = bandera;
    }

    public static Comando de(Tipo t) { return new Comando(t, "", 0, 1, false); }
    public static Comando conTexto(Tipo t, String texto) { return new Comando(t, texto, 0, 1, false); }
    public static Comando conCantidad(Tipo t, int cantidad) { return new Comando(t, "", 0, cantidad, false); }
    public static Comando conNumero(Tipo t, int numero) { return new Comando(t, "", numero, 1, false); }
    public static Comando mover(String direccion, int cantidad) { return new Comando(Tipo.MOVER, direccion, 0, cantidad, false); }
    public static Comando vertical(String direccion, int cantidad) { return new Comando(Tipo.VERTICAL, direccion, 0, cantidad, false); }
    public static Comando numero(int n, String pista) { return new Comando(Tipo.NUMERO, pista, n, 1, false); }
    public static Comando bandera(Tipo t, boolean b) { return new Comando(t, "", 0, 1, b); }

    /** Texto corto en espanol para mostrar en la burbuja de la tele y en el celu. */
    public String describir() {
        switch (tipo) {
            case MOVER: return "Mover " + minusculas(texto) + (cantidad > 1 ? " x" + cantidad : "");
            case VERTICAL: return (texto.equals("ARRIBA") ? "Subir" : "Bajar") + (cantidad > 1 ? " x" + cantidad : "");
            case SELECCIONAR: return "Abrir lo seleccionado";
            case ATRAS: return "Volver";
            case INICIO: return "Ir al inicio";
            case ABRIR_APP: return "Abrir " + texto;
            case BUSCAR: return "Buscar " + texto;
            case ESCRIBIR: return "Escribir " + texto;
            case BORRAR: return "Borrar el texto";
            case IR_A: return "Ir a " + texto;
            case NUMERO: return "N\u00FAmero " + numero;
            case CANAL_NUMERO: return "Canal " + numero;
            case ELEGIR_OPCION: return "Opci\u00F3n " + numero;
            case NUMEROS: return bandera ? "Mostrar n\u00FAmeros" : "Ocultar n\u00FAmeros";
            case VOLUMEN_SUBIR: return "Subir volumen";
            case VOLUMEN_BAJAR: return "Bajar volumen";
            case VOLUMEN_FIJAR: return "Volumen en " + numero;
            case SILENCIO: return "Silencio";
            case MEDIA_PLAY: return "Reproducir";
            case MEDIA_PAUSA: return "Pausa";
            case MEDIA_ADELANTAR: return "Adelantar";
            case MEDIA_RETROCEDER: return "Retroceder";
            case MEDIA_SIGUIENTE: return "Siguiente";
            case MEDIA_ANTERIOR: return "Anterior";
            case CANAL_SUBIR: return "Canal siguiente";
            case CANAL_BAJAR: return "Canal anterior";
            case CONFIRMAR: return bandera ? "S\u00ED" : "No";
            default: return tipo.name();
        }
    }

    private static String minusculas(String s) { return s.toLowerCase(java.util.Locale.ROOT); }

    @Override public String toString() {
        return tipo + "[" + texto + "," + numero + ",x" + cantidad + "," + bandera + "]";
    }

    @Override public boolean equals(Object o) {
        if (!(o instanceof Comando)) return false;
        Comando c = (Comando) o;
        return tipo == c.tipo && texto.equals(c.texto) && numero == c.numero
                && cantidad == c.cantidad && bandera == c.bandera;
    }

    @Override public int hashCode() { return tipo.hashCode() * 31 + texto.hashCode() + numero * 7 + cantidad; }
}
