package com.asistentetv.nucleo;

import java.util.ArrayList;
import java.util.List;

/**
 * Interprete que trabaja mientras la persona habla. Recibe el texto parcial que va dando el
 * reconocedor y entrega cada orden apenas esta completa, sin esperar a que termine la frase.
 *
 * Una orden se considera completa cuando:
 *  - ya empezo otra despues ("abri YouTube y busca...": la primera esta lista), o
 *  - el texto dejo de cambiar un momento (alEstabilizarse), o
 *  - la frase termino (alFinal).
 */
public final class InterpreteEnVivo {
    private final Interprete interprete = new Interprete();
    private boolean espera;
    private int entregados;

    /** La tele pregunto algo y espera "si" o "no". */
    public void esperarConfirmacion(boolean valor) { espera = valor; }

    /** Empieza una frase nueva. */
    public void reiniciar() { entregados = 0; }

    /** Texto parcial: entrega solo los segmentos que ya estan cerrados por uno posterior. */
    public List<Comando> alParcial(String texto) {
        List<Interprete.Segmento> s = interprete.segmentos(texto, espera);
        return entregar(s, s.size() - 1);
    }

    /** El texto no cambio por un momento: entrega tambien el ultimo segmento. */
    public List<Comando> alEstabilizarse(String texto) {
        List<Interprete.Segmento> s = interprete.segmentos(texto, espera);
        return entregar(s, s.size());
    }

    /** Resultado final del reconocedor: entrega lo que falte y deja todo listo para otra frase. */
    public List<Comando> alFinal(String texto) {
        List<Comando> out = alEstabilizarse(texto);
        reiniciar();
        return out;
    }

    /** Cuanto esperar sin cambios antes de ejecutar el ultimo segmento. Los textos libres esperan mas. */
    public int retardoEstableMs(String texto) {
        List<Interprete.Segmento> s = interprete.segmentos(texto, espera);
        if (s.isEmpty()) return 700;
        List<Comando> c = s.get(s.size() - 1).comandos;
        if (c.isEmpty()) return 700;
        Comando.Tipo t = c.get(0).tipo;
        if (t == Comando.Tipo.BUSCAR || t == Comando.Tipo.ESCRIBIR) return 1300;
        if (t == Comando.Tipo.ABRIR_APP || t == Comando.Tipo.IR_A) return 900;
        return 650;
    }

    private List<Comando> entregar(List<Interprete.Segmento> segmentos, int limite) {
        List<Comando> out = new ArrayList<Comando>();
        if (limite > segmentos.size()) limite = segmentos.size();
        for (int i = entregados; i < limite; i++) out.addAll(segmentos.get(i).comandos);
        if (limite > entregados) entregados = limite;
        return out;
    }
}
