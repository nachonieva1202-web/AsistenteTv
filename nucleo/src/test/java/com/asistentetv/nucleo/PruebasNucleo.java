package com.asistentetv.nucleo;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Pruebas sin dependencias: se corren con main(). Si algo falla, el programa termina con error. */
public final class PruebasNucleo {
    private static int hechas, fallos;
    private static final Interprete I = new Interprete();

    static String fmt(Comando c) {
        StringBuilder sb = new StringBuilder(c.tipo.name());
        if (!c.texto.isEmpty()) sb.append('(').append(c.texto).append(')');
        if (c.numero != 0 || c.tipo == Comando.Tipo.VOLUMEN_FIJAR) sb.append('#').append(c.numero);
        if (c.cantidad > 1) sb.append('x').append(c.cantidad);
        if (c.bandera) sb.append('!');
        return sb.toString();
    }

    static String fmt(List<Comando> l) {
        StringBuilder sb = new StringBuilder();
        for (Comando c : l) {
            if (sb.length() > 0) sb.append(" + ");
            sb.append(fmt(c));
        }
        return sb.length() == 0 ? "(nada)" : sb.toString();
    }

    static void dice(String frase, String esperado) { dice(frase, false, esperado); }

    static void dice(String frase, boolean espera, String esperado) {
        hechas++;
        String real = fmt(I.interpretar(frase, espera));
        if (!real.equals(esperado)) {
            fallos++;
            System.out.println("FALLA  \"" + frase + "\"\n   esperado: " + esperado + "\n   obtenido: " + real);
        }
    }

    static void igual(String que, Object esperado, Object real) {
        hechas++;
        if (!String.valueOf(esperado).equals(String.valueOf(real))) {
            fallos++;
            System.out.println("FALLA  " + que + "\n   esperado: " + esperado + "\n   obtenido: " + real);
        }
    }

    public static void main(String[] args) {
        // ---- abrir apps y buscar ----
        dice("abrí YouTube", "ABRIR_APP(YouTube)");
        dice("abre youtube", "ABRIR_APP(youtube)");
        dice("Abrí la app de Netflix", "ABRIR_APP(Netflix)");
        dice("abrime Spotify por favor", "ABRIR_APP(Spotify)");
        dice("poné Netflix", "ABRIR_APP(Netflix)");
        dice("abrí Televisión en vivo", "ABRIR_APP(Televisión en vivo)");
        dice("abrí el cable", "ABRIR_APP(cable)");
        dice("abrí Google Play Store", "ABRIR_APP(Google Play Store)");
        dice("buscá Luck Ra", "BUSCAR(Luck Ra)");
        dice("busca luck ra", "BUSCAR(luck ra)");
        dice("buscar videos de Luck Ra", "BUSCAR(videos de Luck Ra)");
        dice("abrí YouTube y buscá Luck Ra", "ABRIR_APP(YouTube) + BUSCAR(Luck Ra)");
        dice("abrí YouTube buscá Luck Ra", "ABRIR_APP(YouTube) + BUSCAR(Luck Ra)");
        dice("abrí YouTube, buscá Luck Ra", "ABRIR_APP(YouTube) + BUSCAR(Luck Ra)");
        dice("buscá Tom y Jerry", "BUSCAR(Tom y Jerry)");
        dice("buscá Luck Ra y abrí el 3", "BUSCAR(Luck Ra) + NUMERO(opcion)#3");
        dice("escribí Luck Ra", "ESCRIBIR(Luck Ra)");
        dice("no, escribí Luck Ra", "ESCRIBIR(Luck Ra)");
        dice("borrá", "BORRAR");
        dice("borrá todo", "BORRAR");

        // ---- moverse ----
        dice("abajo", "MOVER(ABAJO)");
        dice("ve abajo", "MOVER(ABAJO)");
        dice("andá a la izquierda", "MOVER(IZQUIERDA)");
        dice("ve abajo tres veces", "MOVER(ABAJO)x3");
        dice("abajo tres veces y derecha", "MOVER(ABAJO)x3 + MOVER(DERECHA)");
        dice("dos veces abajo", "MOVER(ABAJO)x2");
        dice("ve abajo a la izquierda", "MOVER(ABAJO) + MOVER(IZQUIERDA)");
        dice("andá arriba a la derecha", "MOVER(ARRIBA) + MOVER(DERECHA)");
        dice("movete a la derecha", "MOVER(DERECHA)");
        dice("un poco a la izquierda", "MOVER(IZQUIERDA)");
        dice("para abajo", "MOVER(ABAJO)");
        dice("bajá", "VERTICAL(ABAJO)");
        dice("bajá tres veces", "VERTICAL(ABAJO)x3");
        dice("subí", "VERTICAL(ARRIBA)");
        dice("ve en la parte superior a aplicaciones", "IR_A(aplicaciones)");
        dice("andá a Aplicaciones", "IR_A(Aplicaciones)");
        dice("ir a la tienda", "IR_A(tienda)");

        // ---- seleccionar y numeros ----
        dice("ese", "SELECCIONAR");
        dice("abrilo", "SELECCIONAR");
        dice("abrí eso", "SELECCIONAR");
        dice("dale", "SELECCIONAR");
        dice("ok", "SELECCIONAR");
        dice("el 3", "NUMERO#3");
        dice("el tres", "NUMERO#3");
        dice("número 3", "NUMERO(opcion)#3");
        dice("abrí el 3", "NUMERO(opcion)#3");
        dice("el tercero", "NUMERO(opcion)#3");
        dice("3", "NUMERO#3");
        dice("poné el 9", "NUMERO#9");
        dice("poné canal 9", "NUMERO(canal)#9");
        dice("buscá el 15", "NUMERO(canal)#15");
        dice("canal 15", "NUMERO(canal)#15");
        dice("el treinta y cinco", "NUMERO#35");
        dice("poné el treinta y cinco", "NUMERO#35");
        dice("mostrame los números", "NUMEROS!");
        dice("sacá los números", "NUMEROS");
        dice("ocultá las opciones", "NUMEROS");

        // ---- volumen ----
        dice("subí el volumen", "VOLUMEN_SUBIR");
        dice("bajá el volumen", "VOLUMEN_BAJAR");
        dice("subí el volumen tres veces", "VOLUMEN_SUBIR x3".replace(" ", ""));
        dice("poné el volumen en 20", "VOLUMEN_FIJAR#20");
        dice("volumen 30", "VOLUMEN_FIJAR#30");
        dice("volumen al máximo", "VOLUMEN_FIJAR#100");
        dice("más fuerte", "VOLUMEN_SUBIR");
        dice("más bajo", "VOLUMEN_BAJAR");
        dice("silencio", "SILENCIO");
        dice("mute", "SILENCIO");

        // ---- canales ----
        dice("canal siguiente", "CANAL_SUBIR");
        dice("canal anterior", "CANAL_BAJAR");
        dice("cambiá de canal", "CANAL_SUBIR");

        // ---- volver, inicio, multimedia ----
        dice("sacá el video", "ATRAS");
        dice("volvé", "ATRAS");
        dice("salí", "ATRAS");
        dice("atrás", "ATRAS");
        dice("cerrá la app", "INICIO");
        dice("cerrá el video", "ATRAS");
        dice("volvé al inicio", "INICIO");
        dice("inicio", "INICIO");
        dice("menú principal", "INICIO");
        dice("pausa", "MEDIA_PAUSA");
        dice("pausá el video", "MEDIA_PAUSA");
        dice("poné pausa", "MEDIA_PAUSA");
        dice("seguí", "MEDIA_PLAY");
        dice("reproducí", "MEDIA_PLAY");
        dice("play", "MEDIA_PLAY");
        dice("adelantá", "MEDIA_ADELANTAR");
        dice("retrocedé", "MEDIA_RETROCEDER");
        dice("siguiente", "MEDIA_SIGUIENTE");

        // ---- confirmaciones ----
        dice("sí", true, "CONFIRMAR!");
        dice("dale", true, "CONFIRMAR!");
        dice("no", true, "CONFIRMAR");
        dice("cancelar", true, "CONFIRMAR");
        dice("sí", false, "(nada)");
        dice("no", false, "(nada)");

        // ---- cosas que no se entienden ----
        dice("", "(nada)");
        dice("hola como estas", "(nada)");

        pruebasEnVivo();
        pruebasApps();
        pruebasProtocolo();

        System.out.println(hechas + " pruebas, " + fallos + " fallos");
        if (fallos > 0) System.exit(1);
    }

    static void pruebasEnVivo() {
        InterpreteEnVivo v = new InterpreteEnVivo();
        igual("parcial 1", "(nada)", fmt(v.alParcial("abrí")));
        igual("parcial 2", "(nada)", fmt(v.alParcial("abrí You")));
        igual("parcial 3", "(nada)", fmt(v.alParcial("abrí YouTube")));
        igual("parcial 4: la primera ya esta lista", "ABRIR_APP(YouTube)", fmt(v.alParcial("abrí YouTube y busca")));
        igual("parcial 5: no repite", "(nada)", fmt(v.alParcial("abrí YouTube y buscá Luck")));
        igual("estable: sale la busqueda", "BUSCAR(Luck)", fmt(v.alEstabilizarse("abrí YouTube y buscá Luck")));
        igual("estable no repite", "(nada)", fmt(v.alEstabilizarse("abrí YouTube y buscá Luck")));
        v.reiniciar();
        igual("final completo", "ABRIR_APP(YouTube) + BUSCAR(Luck Ra)", fmt(v.alFinal("abrí YouTube y buscá Luck Ra")));
        igual("despues del final se empieza de cero", "MOVER(ABAJO)", fmt(v.alFinal("abajo")));

        igual("varias ordenes seguidas", "MOVER(ABAJO)x3 + MOVER(DERECHA)",
                fmt(new InterpreteEnVivo().alFinal("abajo tres veces y derecha")));
        igual("retardo para busqueda", 1300, new InterpreteEnVivo().retardoEstableMs("buscá Luck"));
        igual("retardo para movimiento", 650, new InterpreteEnVivo().retardoEstableMs("abajo"));

        InterpreteEnVivo c = new InterpreteEnVivo();
        c.esperarConfirmacion(true);
        igual("confirmacion en vivo", "CONFIRMAR!", fmt(c.alFinal("sí")));
    }

    static void pruebasApps() {
        List<String> apps = new ArrayList<String>(Arrays.asList("Netflix", "Prime Video", "Televisión en vivo", "Media",
                "YouTube", "YouTube Music", "E-Manual", "Demo Now", "Google Play Juegos", "RC Upgrade", "Google Play Store",
                "Disney+", "Downloader", "HBO Max", "Twitch", "Magma Player", "Kick", "Spotify", "BrowseHere",
                "Send Files to TV", "Configuración"));
        String[][] casos = {
                {"YouTube", "YouTube"}, {"youtube", "YouTube"}, {"you tube", "YouTube"}, {"YouTube Music", "YouTube Music"},
                {"netflix", "Netflix"}, {"prime", "Prime Video"}, {"prime video", "Prime Video"}, {"amazon", "Prime Video"},
                {"televisión en vivo", "Televisión en vivo"}, {"cable", "Televisión en vivo"}, {"los canales", "Televisión en vivo"},
                {"la tele", "Televisión en vivo"}, {"hbo", "HBO Max"}, {"disney", "Disney+"}, {"spotify", "Spotify"},
                {"play store", "Google Play Store"}, {"tienda", "Google Play Store"}, {"twitch", "Twitch"},
                {"ajustes", "Configuración"}, {"configuración", "Configuración"}, {"descargas", "Downloader"},
                {"downloader", "Downloader"}, {"yutub", "YouTube"}, {"netflis", "Netflix"},
        };
        for (String[] c : casos) {
            int i = CoincidenciaApps.mejor(c[0], apps);
            igual("app \"" + c[0] + "\"", c[1], i < 0 ? "(ninguna)" : apps.get(i));
        }
        igual("app inexistente", -1, CoincidenciaApps.mejor("zoom", apps));
    }

    static void pruebasProtocolo() {
        Comando[] cs = {
                Comando.conTexto(Comando.Tipo.BUSCAR, "Luck Ra"),
                Comando.mover("ABAJO", 3),
                Comando.numero(9, "canal"),
                Comando.bandera(Comando.Tipo.NUMEROS, true),
                Comando.conNumero(Comando.Tipo.VOLUMEN_FIJAR, 20),
                Comando.conTexto(Comando.Tipo.ESCRIBIR, "con\ttab y\nsalto"),
        };
        for (Comando c : cs) {
            String linea = Protocolo.codificar(c);
            Comando d = Protocolo.decodificar(Protocolo.partir(linea));
            Comando esperado = c.texto.contains("\t")
                    ? Comando.conTexto(Comando.Tipo.ESCRIBIR, "con tab y salto") : c;
            igual("ida y vuelta " + c.tipo, esperado, d);
        }
        igual("mensaje roto", null, Protocolo.decodificar(Protocolo.partir("CMD\tNO_EXISTE\t\t0\t1\t0")));
    }
}
