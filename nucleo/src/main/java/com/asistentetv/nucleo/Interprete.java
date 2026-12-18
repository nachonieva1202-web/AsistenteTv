package com.asistentetv.nucleo;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Entiende frases en espanol (con voseo) y las convierte en comandos. No usa IA: son reglas.
 * Una frase puede traer varias ordenes ("abri YouTube y busca Luck Ra"); se separan en segmentos.
 */
public final class Interprete {

    /** Un trozo de la frase y lo que se entendio de el (comandos vacios = no se entendio). */
    public static final class Segmento {
        public final String texto;
        public final List<Comando> comandos;

        Segmento(String texto, List<Comando> comandos) {
            this.texto = texto;
            this.comandos = comandos;
        }
    }

    private static Set<String> set(String... a) { return new HashSet<String>(Arrays.asList(a)); }

    private static final Set<String> CONECTORES = set("y", "e", "luego", "despues", "entonces", "tambien", "ademas");
    private static final Set<String> RELLENO = set("por", "favor", "porfa", "che", "ahora", "bueno", "entonces",
            "luego", "despues", "y", "e", "tambien", "ademas");

    private static final Set<String> BUSCAR = set("busca", "buscar", "buscame", "buscalo");
    private static final Set<String> ESCRIBIR = set("escribi", "escribe", "escribir", "escribime", "tipea", "tipear");
    private static final Set<String> BORRAR = set("borra", "borrar", "borralo", "elimina", "eliminar", "limpia", "limpiar");
    private static final Set<String> ABRIR = set("abri", "abre", "abrir", "abra", "abrime", "lanza", "lanzar",
            "lanzame", "ejecuta", "ejecutar", "entra", "entrar");
    private static final Set<String> PONER = set("pone", "poner", "ponga", "poneme", "pon");
    private static final Set<String> IR = set("anda", "ve", "ir", "vamos", "llevame", "lleva", "llevalo", "dirigite");
    private static final Set<String> MOVER = set("mueve", "move", "mover", "movete", "mueva", "desplaza",
            "desplazate", "desplazar", "correte");
    private static final Set<String> DIRS = set("arriba", "abajo", "izquierda", "derecha");
    private static final Set<String> SUBE = set("subi", "sube", "subir", "subile", "suba", "aumenta", "aumentar", "aumentale");
    private static final Set<String> BAJA = set("baja", "bajar", "bajale", "baje", "disminui", "disminuir", "reduci", "reducir");
    private static final Set<String> ATRAS = set("atras", "volve", "volver", "vuelve", "vuelva", "regresa", "regresar",
            "sali", "salir", "saca", "sacar");
    private static final Set<String> CERRAR = set("cerra", "cerrar", "cierra", "cierre");
    private static final Set<String> SELECCION = set("ok", "oka", "okey", "okay", "ese", "esa", "eso", "dale",
            "selecciona", "seleccionar", "elegi", "elegir", "abrilo", "abrila", "aceptar", "acepta");
    private static final Set<String> SI = set("si", "sip", "claro", "confirmo", "confirmar", "acepto", "aceptar",
            "dale", "ok", "okey", "obvio", "correcto", "afirmativo", "adelante");
    private static final Set<String> NO = set("no", "cancelar", "cancela", "nunca", "negativo", "nope");
    private static final Set<String> PAUSA = set("pausa", "pausar", "pausalo", "pausame", "frena", "frenalo", "deten",
            "detene", "detenelo", "stop");
    private static final Set<String> PLAY = set("segui", "seguir", "sigue", "continua", "continuar", "reproduci",
            "reproducir", "reproducilo", "play", "resumi", "reanuda", "reanudar");
    private static final Set<String> ADELANTAR = set("adelanta", "adelantar", "adelantalo", "avanza", "avanzar");
    private static final Set<String> RETROCEDER = set("retrocede", "retroceder", "rebobina", "rebobinar", "atrasa", "atrasar");
    private static final Set<String> SILENCIO = set("silencio", "mute", "mutea", "mutear", "silencia", "silenciar");
    private static final Set<String> SIGUIENTE = set("siguiente", "proximo", "proxima", "next");
    private static final Set<String> ANTERIOR = set("anterior", "previo", "previa", "previous");
    private static final Set<String> OCULTAR = set("oculta", "ocultar", "saca", "sacar", "quita", "quitar", "esconde",
            "esconder", "sin", "apaga", "apagar", "desactiva", "desactivar");
    private static final Set<String> GENERICAS_APP = set("el", "la", "lo", "los", "las", "a", "al", "un", "una", "app",
            "aplicacion", "programa", "de", "del");
    private static final Set<String> GENERICAS_ETIQUETA = set("el", "la", "los", "las", "a", "al", "en", "de", "del",
            "pestana", "solapa", "seccion", "boton", "opcion", "parte", "superior", "inferior", "arriba", "menu");
    private static final Set<String> RELLENO_FINAL = set("por", "favor", "porfa", "ahi", "ya", "ahora");
    private static final Set<String> PALABRAS_DE_DIRECCION = set("a", "la", "el", "hacia", "para", "de", "al", "un",
            "una", "poco", "y", "o", "mas", "otra", "otro", "vez", "veces", "despues", "luego", "ir", "lado");

    /** Verbos que empiezan una orden sin ambiguedad: se puede cortar la frase ahi sin conector. */
    private static final Set<String> FUERTES = new HashSet<String>();
    /** Palabras con las que puede empezar una orden despues de "y". */
    private static final Set<String> INICIOS = new HashSet<String>();

    static {
        FUERTES.addAll(ABRIR);
        FUERTES.addAll(BUSCAR);
        FUERTES.addAll(ESCRIBIR);
        FUERTES.addAll(BORRAR);
        FUERTES.addAll(PONER);
        FUERTES.addAll(MOVER);
        FUERTES.addAll(Arrays.asList("anda", "llevame", "volve", "volver", "sali", "salir", "saca", "sacar", "cerra",
                "cerrar", "pausa", "pausar", "segui", "continua", "reproduci", "reproducir", "adelanta", "retrocede",
                "silencio", "mute", "mutea", "subi", "sube", "baja", "bajar", "mostrame", "oculta", "ocultar"));
        INICIOS.addAll(FUERTES);
        INICIOS.addAll(DIRS);
        INICIOS.addAll(IR);
        INICIOS.addAll(SELECCION);
        INICIOS.addAll(Arrays.asList("atras", "inicio", "home", "volumen", "mas", "menos", "numeros", "canal",
                "numero", "opcion", "si", "no", "cambia", "cambiar"));
    }

    private static final int LIBRE = 1, APP = 2, OTRO = 3;

    /** Todos los comandos de una frase, en orden. */
    public List<Comando> interpretar(String texto, boolean esperaConfirmacion) {
        List<Comando> out = new ArrayList<Comando>();
        for (Segmento s : segmentos(texto, esperaConfirmacion)) out.addAll(s.comandos);
        return out;
    }

    public List<Segmento> segmentos(String texto, boolean esperaConfirmacion) {
        return new Analisis(texto, esperaConfirmacion).segmentar();
    }

    // ------------------------------------------------------------------------------------------

    private static final class Analisis {
        final boolean espera;
        final String[] orig;
        final String[] norm;
        final boolean[] coma; // la palabra termina en coma o punto
        final int n;

        Analisis(String texto, boolean espera) {
            this.espera = espera;
            List<String> o = new ArrayList<String>();
            List<String> m = new ArrayList<String>();
            List<Boolean> c = new ArrayList<Boolean>();
            if (texto != null) {
                for (String w : texto.trim().split("\\s+")) {
                    String nw = Textos.normalizar(w).replace(" ", "");
                    if (nw.isEmpty()) continue;
                    o.add(limpiarBordes(w));
                    m.add(nw);
                    c.add(w.endsWith(",") || w.endsWith(".") || w.endsWith(";"));
                }
            }
            n = o.size();
            orig = o.toArray(new String[0]);
            norm = m.toArray(new String[0]);
            coma = new boolean[n];
            for (int i = 0; i < n; i++) coma[i] = c.get(i);
        }

        static String limpiarBordes(String w) {
            int a = 0, b = w.length();
            while (a < b && !Character.isLetterOrDigit(w.charAt(a))) a++;
            while (b > a && !Character.isLetterOrDigit(w.charAt(b - 1))) b--;
            return w.substring(a, b);
        }

        // ---- segmentacion ----

        boolean parteDeNumero(int i) {
            if (!norm[i].equals("y") || i == 0 || i + 1 >= n) return false;
            int d = Textos.palabraANumero(norm[i - 1]);
            int u = Textos.palabraANumero(norm[i + 1]);
            return d >= 30 && d % 10 == 0 && u >= 1 && u <= 9;
        }

        boolean esInicio(int i) {
            if (i >= n) return false;
            String w = norm[i];
            if (INICIOS.contains(w)) return true;
            if ((w.equals("a") || w.equals("hacia") || w.equals("para")) && i + 1 < n) {
                int j = i + 1;
                while (j < n && (norm[j].equals("la") || norm[j].equals("el"))) j++;
                return j < n && DIRS.contains(norm[j]);
            }
            return false;
        }

        int tipoDe(int desde) {
            int a = saltarRelleno(desde, n);
            if (a >= n) return OTRO;
            String w = norm[a];
            if (BUSCAR.contains(w) || ESCRIBIR.contains(w)) return LIBRE;
            if (ABRIR.contains(w) || PONER.contains(w)) return APP;
            return OTRO;
        }

        List<Segmento> segmentar() {
            List<int[]> cortes = new ArrayList<int[]>();
            int ini = 0;
            for (int i = 1; i < n; i++) {
                int tipo = tipoDe(ini);
                boolean conector = CONECTORES.contains(norm[i]) && !parteDeNumero(i);
                boolean cortar = false;
                int siguiente = i;
                if (tipo == LIBRE) {
                    if (conector && i + 1 < n && FUERTES.contains(norm[i + 1])) { cortar = true; siguiente = i + 1; }
                    else if (coma[i - 1] && FUERTES.contains(norm[i])) { cortar = true; }
                } else if (tipo == APP) {
                    if (FUERTES.contains(norm[i])) { cortar = true; }
                    else if (conector && i + 1 < n && esInicio(i + 1)) { cortar = true; siguiente = i + 1; }
                    else if (coma[i - 1] && esInicio(i)) { cortar = true; }
                } else {
                    if (conector) { cortar = true; siguiente = i + 1; }
                    else if (FUERTES.contains(norm[i])) { cortar = true; }
                }
                if (cortar) {
                    cortes.add(new int[]{ini, i});
                    ini = siguiente;
                    i = ini; // el for suma 1
                }
            }
            if (ini < n) cortes.add(new int[]{ini, n});
            List<Segmento> out = new ArrayList<Segmento>();
            for (int[] c : cortes) {
                if (c[0] >= c[1]) continue;
                List<Comando> cmds = parsear(c[0], c[1]);
                out.add(new Segmento(texto(c[0], c[1]), cmds));
            }
            return out;
        }

        // ---- ayudas ----

        int saltarRelleno(int a, int b) {
            while (a < b) {
                if (RELLENO.contains(norm[a])) a++;
                else if (norm[a].equals("a") && a + 1 < b && norm[a + 1].equals("ver")) a += 2;
                else if (norm[a].equals("no") && b - a > 1) a++;
                else break;
            }
            return a;
        }

        String texto(int a, int b) {
            StringBuilder sb = new StringBuilder();
            for (int i = a; i < b; i++) {
                if (sb.length() > 0) sb.append(' ');
                sb.append(orig[i]);
            }
            return sb.toString();
        }

        boolean tiene(int a, int b, String w) {
            for (int i = a; i < b; i++) if (norm[i].equals(w)) return true;
            return false;
        }

        boolean tieneAlguno(int a, int b, Set<String> ws) {
            for (int i = a; i < b; i++) if (ws.contains(norm[i])) return true;
            return false;
        }

        boolean par(int a, int b, String x, String y) {
            for (int i = a; i + 1 < b; i++) if (norm[i].equals(x) && norm[i + 1].equals(y)) return true;
            return false;
        }

        /** Primer numero dicho en el rango, o -1. */
        int primerNumero(int a, int b) {
            for (int i = a; i < b; i++) {
                int[] r = Textos.leerNumero(norm, i, b);
                if (r != null) return r[0];
            }
            return -1;
        }

        /** "tres veces", "una vez". Por defecto 1. */
        int veces(int a, int b) {
            for (int i = a; i < b; i++) {
                int[] r = Textos.leerNumero(norm, i, b);
                if (r == null) continue;
                int j = i + r[1];
                if (j < b && (norm[j].equals("veces") || norm[j].equals("vez"))) return clamp(r[0]);
            }
            return 1;
        }

        int clamp(int v) { return v < 1 ? 1 : (v > 20 ? 20 : v); }

        int finSinRelleno(int a, int b) {
            while (b > a && RELLENO_FINAL.contains(norm[b - 1])) b--;
            return b;
        }

        List<Comando> uno(Comando c) { return Collections.singletonList(c); }

        List<Comando> nada() { return Collections.<Comando>emptyList(); }

        /** Todas las palabras son de direccion, numeros o relleno de direccion. */
        boolean soloDirecciones(int a, int b) {
            boolean hay = false;
            for (int i = a; i < b; i++) {
                String w = norm[i];
                if (DIRS.contains(w)) hay = true;
                else if (PALABRAS_DE_DIRECCION.contains(w) || Textos.palabraANumero(w) >= 0) continue;
                else return false;
            }
            return hay;
        }

        List<Comando> direcciones(int a, int b) {
            List<Comando> out = new ArrayList<Comando>();
            int pendiente = 0;
            boolean ultimoConCuenta = false;
            for (int i = a; i < b; i++) {
                String w = norm[i];
                if (DIRS.contains(w)) {
                    out.add(Comando.mover(w.toUpperCase(java.util.Locale.ROOT), pendiente > 0 ? clamp(pendiente) : 1));
                    ultimoConCuenta = pendiente > 0;
                    pendiente = 0;
                    continue;
                }
                int[] r = Textos.leerNumero(norm, i, b);
                if (r == null) continue;
                int j = i + r[1];
                if (j < b && (norm[j].equals("veces") || norm[j].equals("vez"))) j++;
                boolean sigueDireccion = false;
                for (int k = j; k < b; k++) {
                    if (DIRS.contains(norm[k])) { sigueDireccion = true; break; }
                    if (!PALABRAS_DE_DIRECCION.contains(norm[k])) break;
                }
                if (sigueDireccion || out.isEmpty() || ultimoConCuenta) {
                    pendiente = r[0];
                } else {
                    Comando u = out.remove(out.size() - 1);
                    out.add(Comando.mover(u.texto, clamp(r[0])));
                    ultimoConCuenta = true;
                }
                i = j - 1;
            }
            return out;
        }

        /** Orden de multimedia dentro del rango, o null. */
        Comando multimedia(int a, int b) {
            if (tieneAlguno(a, b, PAUSA)) return Comando.de(Comando.Tipo.MEDIA_PAUSA);
            if (tieneAlguno(a, b, PLAY)) return Comando.de(Comando.Tipo.MEDIA_PLAY);
            if (tieneAlguno(a, b, ADELANTAR)) return Comando.conCantidad(Comando.Tipo.MEDIA_ADELANTAR, veces(a, b));
            if (tieneAlguno(a, b, RETROCEDER)) return Comando.conCantidad(Comando.Tipo.MEDIA_RETROCEDER, veces(a, b));
            if (b - a <= 4) {
                if (tieneAlguno(a, b, SIGUIENTE)) return Comando.de(Comando.Tipo.MEDIA_SIGUIENTE);
                if (tieneAlguno(a, b, ANTERIOR)) return Comando.de(Comando.Tipo.MEDIA_ANTERIOR);
            }
            return null;
        }

        /** "el 9", "canal 15", "numero 3", "15": devuelve {numero, pista} con pista 0 ninguna, 1 canal, 2 opcion; o null. */
        int[] patronNumero(int a, int b) {
            int pista = 0;
            int i = a;
            while (i < b) {
                String w = norm[i];
                if (w.equals("el") || w.equals("la") || w.equals("al") || w.equals("a")) { i++; continue; }
                if (w.equals("canal") || w.equals("canales")) { pista = 1; i++; continue; }
                if (w.equals("numero") || w.equals("nro") || w.equals("opcion") || w.equals("resultado")
                        || w.equals("video") || w.equals("n")) { pista = 2; i++; continue; }
                break;
            }
            if (i >= b) return null;
            int ord = Textos.ordinal(norm[i]);
            if (ord > 0 && i + 1 == b) return new int[]{ord, 2};
            int[] r = Textos.leerNumero(norm, i, b);
            if (r == null || i + r[1] != b) return null;
            return new int[]{r[0], pista};
        }

        Comando deNumero(int[] p) {
            String pista = p[1] == 1 ? "canal" : (p[1] == 2 ? "opcion" : "");
            return Comando.numero(p[0], pista);
        }

        // ---- reglas ----

        List<Comando> parsear(int desde, int hasta) {
            int a = saltarRelleno(desde, hasta);
            int b = hasta;
            if (a >= b) return nada();
            String primera = norm[a];
            int cuantas = b - a;

            // Confirmaciones (solo cuando la tele esta esperando una respuesta)
            if (espera) {
                if (SI.contains(primera) && cuantas <= 2) return uno(Comando.bandera(Comando.Tipo.CONFIRMAR, true));
                if (NO.contains(primera) && cuantas <= 3) return uno(Comando.bandera(Comando.Tipo.CONFIRMAR, false));
                if (primera.equals("mejor") && cuantas == 2 && norm[a + 1].equals("no")) {
                    return uno(Comando.bandera(Comando.Tipo.CONFIRMAR, false));
                }
            }

            // Buscar
            if (BUSCAR.contains(primera)) {
                int fin = finSinRelleno(a + 1, b);
                if (fin <= a + 1) return nada();
                int[] p = patronNumero(a + 1, fin);
                if (p != null && p[1] != 2) return uno(Comando.numero(p[0], "canal"));
                return uno(Comando.conTexto(Comando.Tipo.BUSCAR, texto(a + 1, fin)));
            }
            // Escribir
            if (ESCRIBIR.contains(primera)) {
                int fin = finSinRelleno(a + 1, b);
                if (fin <= a + 1) return nada();
                return uno(Comando.conTexto(Comando.Tipo.ESCRIBIR, texto(a + 1, fin)));
            }
            if (BORRAR.contains(primera)) return uno(Comando.de(Comando.Tipo.BORRAR));

            // Numeros en pantalla
            if (tiene(a, b, "numeros") || tiene(a, b, "opciones") || primera.equals("numera")
                    || primera.equals("numerar") || primera.equals("enumera")) {
                return uno(Comando.bandera(Comando.Tipo.NUMEROS, !tieneAlguno(a, b, OCULTAR)));
            }

            // Volumen
            if (tiene(a, b, "volumen") || tiene(a, b, "sonido")) {
                int nro = primerNumero(a, b);
                boolean fijar = nro >= 0 && veces(a, b) == 1 && !tiene(a, b, "veces") && !tiene(a, b, "vez");
                if (fijar) return uno(Comando.conNumero(Comando.Tipo.VOLUMEN_FIJAR, nro > 100 ? 100 : nro));
                if (tiene(a, b, "maximo")) return uno(Comando.conNumero(Comando.Tipo.VOLUMEN_FIJAR, 100));
                if (tiene(a, b, "minimo")) return uno(Comando.conNumero(Comando.Tipo.VOLUMEN_FIJAR, 0));
                if (tieneAlguno(a, b, SUBE) || tiene(a, b, "alto") || tiene(a, b, "fuerte") || tiene(a, b, "mas")) {
                    return uno(Comando.conCantidad(Comando.Tipo.VOLUMEN_SUBIR, veces(a, b)));
                }
                if (tieneAlguno(a, b, BAJA) || tiene(a, b, "bajo") || tiene(a, b, "menos")) {
                    return uno(Comando.conCantidad(Comando.Tipo.VOLUMEN_BAJAR, veces(a, b)));
                }
            }
            if (par(a, b, "mas", "fuerte") || par(a, b, "mas", "alto") || par(a, b, "mas", "volumen")
                    || tiene(a, b, "subile") || tiene(a, b, "aumentale")) {
                return uno(Comando.conCantidad(Comando.Tipo.VOLUMEN_SUBIR, veces(a, b)));
            }
            if (par(a, b, "mas", "bajo") || par(a, b, "mas", "despacio") || par(a, b, "menos", "volumen")
                    || par(a, b, "menos", "fuerte") || tiene(a, b, "bajale")) {
                return uno(Comando.conCantidad(Comando.Tipo.VOLUMEN_BAJAR, veces(a, b)));
            }
            if (SILENCIO.contains(primera) || (cuantas <= 3 && tieneAlguno(a, b, SILENCIO))) {
                return uno(Comando.de(Comando.Tipo.SILENCIO));
            }

            boolean verboApp = ABRIR.contains(primera) || PONER.contains(primera);

            // Canales
            if (tiene(a, b, "canal") || tiene(a, b, "canales")) {
                int nro = primerNumero(a, b);
                if (nro >= 0) return uno(Comando.numero(nro, "canal"));
                if (!verboApp) {
                    if (tieneAlguno(a, b, SIGUIENTE) || tieneAlguno(a, b, SUBE) || tiene(a, b, "arriba")
                            || tiene(a, b, "mas") || tiene(a, b, "cambia") || tiene(a, b, "cambiar") || tiene(a, b, "otro")) {
                        return uno(Comando.conCantidad(Comando.Tipo.CANAL_SUBIR, veces(a, b)));
                    }
                    if (tieneAlguno(a, b, ANTERIOR) || tieneAlguno(a, b, BAJA) || tiene(a, b, "abajo") || tiene(a, b, "menos")) {
                        return uno(Comando.conCantidad(Comando.Tipo.CANAL_BAJAR, veces(a, b)));
                    }
                }
            }

            // Abrir una app
            if (ABRIR.contains(primera)) {
                int i = a + 1;
                int fin = finSinRelleno(i, b);
                while (i < fin && GENERICAS_APP.contains(norm[i])) i++;
                if (i >= fin) return uno(Comando.de(Comando.Tipo.SELECCIONAR));
                String w = norm[i];
                if (w.equals("eso") || w.equals("ese") || w.equals("esa") || w.equals("esto") || w.equals("este")
                        || w.equals("esta")) return uno(Comando.de(Comando.Tipo.SELECCIONAR));
                int[] p = patronNumero(a + 1, fin);
                if (p != null) return uno(Comando.numero(p[0], p[1] == 1 ? "canal" : "opcion"));
                if (esInicioPantalla(i, fin)) return uno(Comando.de(Comando.Tipo.INICIO));
                return uno(Comando.conTexto(Comando.Tipo.ABRIR_APP, texto(i, fin)));
            }
            // Poner: canal, volumen, pausa o una app
            if (PONER.contains(primera)) {
                int fin = finSinRelleno(a + 1, b);
                if (fin <= a + 1) return nada();
                Comando m = multimedia(a + 1, fin);
                if (m != null) return uno(m);
                int[] p = patronNumero(a + 1, fin);
                if (p != null) return uno(deNumero(p));
                int i = a + 1;
                while (i < fin && GENERICAS_APP.contains(norm[i])) i++;
                if (i >= fin) return nada();
                if (esInicioPantalla(i, fin)) return uno(Comando.de(Comando.Tipo.INICIO));
                return uno(Comando.conTexto(Comando.Tipo.ABRIR_APP, texto(i, fin)));
            }

            // Ir a...
            if (IR.contains(primera)) {
                int fin = finSinRelleno(a + 1, b);
                if (soloDirecciones(a + 1, fin)) return direcciones(a + 1, fin);
                if (esInicioPantalla(a + 1, fin)) return uno(Comando.de(Comando.Tipo.INICIO));
                if (tiene(a + 1, fin, "atras") && fin - a <= 3) return uno(Comando.de(Comando.Tipo.ATRAS));
                int i = a + 1;
                // "en la parte superior a Aplicaciones": la etiqueta es lo que viene despues del ultimo "a"
                for (int k = fin - 1; k > a + 1; k--) {
                    if (norm[k].equals("a") || norm[k].equals("al")) { i = k + 1; break; }
                }
                while (i < fin && GENERICAS_ETIQUETA.contains(norm[i])) i++;
                if (i >= fin) return nada();
                return uno(Comando.conTexto(Comando.Tipo.IR_A, texto(i, fin)));
            }

            // Mover
            if (MOVER.contains(primera) && soloDirecciones(a + 1, b)) return direcciones(a + 1, b);
            if (soloDirecciones(a, b)) return direcciones(a, b);

            // Multimedia
            Comando m = multimedia(a, b);
            if (m != null && !verboApp) return uno(m);

            // Subir / bajar sueltos
            if (SUBE.contains(primera)) return uno(Comando.vertical("ARRIBA", veces(a + 1, b)));
            if (BAJA.contains(primera)) return uno(Comando.vertical("ABAJO", veces(a + 1, b)));

            // Volver
            if (ATRAS.contains(primera)) {
                if (esInicioPantalla(a + 1, b) || tiene(a + 1, b, "inicio") || tiene(a + 1, b, "home")) {
                    return uno(Comando.de(Comando.Tipo.INICIO));
                }
                return uno(Comando.de(Comando.Tipo.ATRAS));
            }
            if (CERRAR.contains(primera)) {
                if (tiene(a + 1, b, "app") || tiene(a + 1, b, "aplicacion") || tiene(a + 1, b, "programa")) {
                    return uno(Comando.de(Comando.Tipo.INICIO));
                }
                if (tiene(a + 1, b, "video") || tiene(a + 1, b, "pelicula") || tiene(a + 1, b, "serie")
                        || tiene(a + 1, b, "capitulo") || tiene(a + 1, b, "reproductor") || tiene(a + 1, b, "ventana")
                        || tiene(a + 1, b, "menu") || tiene(a + 1, b, "esto")) {
                    return uno(Comando.de(Comando.Tipo.ATRAS));
                }
                return uno(Comando.de(Comando.Tipo.INICIO));
            }
            if (primera.equals("inicio") || primera.equals("home") || esInicioPantalla(a, b)) {
                return uno(Comando.de(Comando.Tipo.INICIO));
            }

            // Aceptar lo seleccionado
            if (SELECCION.contains(primera) && cuantas <= 3) return uno(Comando.de(Comando.Tipo.SELECCIONAR));

            // Solo un numero: "el 3", "numero 3", "el tercero"
            int[] p = patronNumero(a, b);
            if (p != null) return uno(deNumero(p));

            return nada();
        }

        boolean esInicioPantalla(int a, int b) {
            if (a >= b) return false;
            if (par(a, b, "menu", "principal") || par(a, b, "pantalla", "principal")
                    || par(a, b, "pantalla", "de") && tiene(a, b, "inicio")) return true;
            return b - a <= 2 && (tiene(a, b, "inicio") || tiene(a, b, "home"));
        }
    }
}
