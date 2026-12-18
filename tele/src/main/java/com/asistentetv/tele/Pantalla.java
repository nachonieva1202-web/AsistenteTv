package com.asistentetv.tele;

import android.graphics.Rect;
import android.view.accessibility.AccessibilityNodeInfo;

import com.asistentetv.nucleo.Textos;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedList;
import java.util.List;

/** Lee lo que hay en la pantalla de la tele a traves de accesibilidad. */
final class Pantalla {
    private Pantalla() {}

    private static final int MAX_NODOS = 4000;
    private static final int MAX_NUMEROS = 30;

    static final class Elemento {
        AccessibilityNodeInfo nodo;
        final Rect r = new Rect();
        String texto = "";
    }

    static String textoDe(AccessibilityNodeInfo n) {
        if (n == null) return "";
        CharSequence t = n.getText();
        if (t != null && t.length() > 0) return t.toString();
        CharSequence d = n.getContentDescription();
        if (d != null && d.length() > 0) return d.toString();
        return "";
    }

    /** Todos los nodos, en anchura, con tope para no trabarse en pantallas enormes. */
    static List<AccessibilityNodeInfo> todos(AccessibilityNodeInfo raiz) {
        List<AccessibilityNodeInfo> out = new ArrayList<AccessibilityNodeInfo>();
        if (raiz == null) return out;
        LinkedList<AccessibilityNodeInfo> cola = new LinkedList<AccessibilityNodeInfo>();
        cola.add(raiz);
        while (!cola.isEmpty() && out.size() < MAX_NODOS) {
            AccessibilityNodeInfo n = cola.removeFirst();
            out.add(n);
            int hijos = n.getChildCount();
            for (int i = 0; i < hijos; i++) {
                AccessibilityNodeInfo h = n.getChild(i);
                if (h != null) cola.add(h);
            }
        }
        return out;
    }

    static boolean visible(AccessibilityNodeInfo n) {
        if (!n.isVisibleToUser()) return false;
        Rect r = new Rect();
        n.getBoundsInScreen(r);
        return r.width() > 0 && r.height() > 0;
    }

    /** Campo donde se puede escribir: el que tiene el foco o, si no, el primero visible. */
    static AccessibilityNodeInfo campoTexto(AccessibilityNodeInfo raiz) {
        if (raiz == null) return null;
        AccessibilityNodeInfo foco = raiz.findFocus(AccessibilityNodeInfo.FOCUS_INPUT);
        if (foco != null && foco.isEditable()) return foco;
        AccessibilityNodeInfo primero = null;
        for (AccessibilityNodeInfo n : todos(raiz)) {
            if (!n.isEditable() || !visible(n)) continue;
            if (n.isFocused()) return n;
            if (primero == null) primero = n;
        }
        return primero;
    }

    /** Nodo visible cuyo texto se parece a lo pedido. Devuelve null si ninguno se acerca. */
    static AccessibilityNodeInfo buscarPorTexto(AccessibilityNodeInfo raiz, String pedido) {
        String buscado = Textos.normalizar(pedido);
        if (buscado.isEmpty()) return null;
        String compacto = buscado.replace(" ", "");
        AccessibilityNodeInfo mejor = null;
        int mejorPuntos = 0;
        for (AccessibilityNodeInfo n : todos(raiz)) {
            if (!visible(n)) continue;
            String t = Textos.normalizar(textoDe(n));
            if (t.isEmpty()) continue;
            int puntos = 0;
            if (t.equals(buscado)) puntos = 100;
            else if ((" " + t + " ").contains(" " + buscado + " ")) puntos = 85 - Math.min(20, t.length() - buscado.length());
            else if (t.contains(buscado)) puntos = 60 - Math.min(10, t.length() - buscado.length());
            else if (compacto.length() >= 4 && Textos.distancia(t.replace(" ", ""), compacto) <= 1) puntos = 65;
            if (puntos > mejorPuntos) {
                mejorPuntos = puntos;
                mejor = n;
            }
        }
        return mejorPuntos >= 55 ? mejor : null;
    }

    /** Texto del nodo mas el de sus hijos cercanos (una tarjeta suele tener el titulo en un hijo). */
    static String textoCompleto(AccessibilityNodeInfo n) {
        StringBuilder sb = new StringBuilder();
        juntar(n, sb, 0);
        return sb.toString().trim();
    }

    private static void juntar(AccessibilityNodeInfo n, StringBuilder sb, int nivel) {
        if (n == null || nivel > 3 || sb.length() > 200) return;
        String t = textoDe(n);
        if (!t.isEmpty()) sb.append(t).append(' ');
        int hijos = n.getChildCount();
        for (int i = 0; i < hijos; i++) juntar(n.getChild(i), sb, nivel + 1);
    }

    static AccessibilityNodeInfo enfocado(AccessibilityNodeInfo raiz) {
        if (raiz == null) return null;
        AccessibilityNodeInfo f = raiz.findFocus(AccessibilityNodeInfo.FOCUS_INPUT);
        if (f == null) f = raiz.findFocus(AccessibilityNodeInfo.FOCUS_ACCESSIBILITY);
        return f;
    }

    /** Elementos que se pueden elegir, en orden de lectura (de arriba a abajo, de izquierda a derecha). */
    static List<Elemento> seleccionables(AccessibilityNodeInfo raiz, int anchoPantalla, int altoPantalla, String paqueteExcluido) {
        List<Elemento> candidatos = new ArrayList<Elemento>();
        for (AccessibilityNodeInfo n : todos(raiz)) {
            if (!n.isEnabled() || !(n.isClickable() || n.isFocusable()) || !visible(n)) continue;
            if (n.isScrollable() && !n.isClickable()) continue;
            CharSequence pkg = n.getPackageName();
            if (pkg != null && pkg.toString().equals(paqueteExcluido)) continue;
            Rect r = new Rect();
            n.getBoundsInScreen(r);
            if (r.width() < 24 || r.height() < 24) continue;
            if (r.width() * (long) r.height() > 0.85 * anchoPantalla * (long) altoPantalla) continue;
            Elemento e = new Elemento();
            e.nodo = n;
            e.r.set(r);
            candidatos.add(e);
        }

        // Fuera los repetidos: mismo lugar casi exacto
        List<Elemento> unicos = new ArrayList<Elemento>();
        for (Elemento e : candidatos) {
            boolean repetido = false;
            for (Elemento u : unicos) {
                if (parecidos(e.r, u.r)) {
                    repetido = true;
                    break;
                }
            }
            if (!repetido) unicos.add(e);
        }

        // Fuera los contenedores que encierran a dos o mas elementos
        List<Elemento> hojas = new ArrayList<Elemento>();
        for (Elemento e : unicos) {
            int dentro = 0;
            for (Elemento o : unicos) {
                if (o != e && e.r.contains(o.r)) dentro++;
            }
            if (dentro < 2) hojas.add(e);
        }

        List<Elemento> orden = enOrdenDeLectura(hojas);
        if (orden.size() > MAX_NUMEROS) orden = new ArrayList<Elemento>(orden.subList(0, MAX_NUMEROS));
        for (Elemento e : orden) e.texto = textoCompleto(e.nodo);
        return orden;
    }

    private static boolean parecidos(Rect a, Rect b) {
        Rect i = new Rect();
        if (!i.setIntersect(a, b)) return false;
        long inter = i.width() * (long) i.height();
        long union = a.width() * (long) a.height() + b.width() * (long) b.height() - inter;
        return union > 0 && inter * 100 / union >= 85;
    }

    /** Agrupa en filas por altura parecida y ordena cada fila de izquierda a derecha. */
    private static List<Elemento> enOrdenDeLectura(List<Elemento> l) {
        List<Elemento> porAltura = new ArrayList<Elemento>(l);
        Collections.sort(porAltura, new Comparator<Elemento>() {
            @Override public int compare(Elemento a, Elemento b) {
                return Integer.compare(a.r.centerY(), b.r.centerY());
            }
        });
        List<Elemento> out = new ArrayList<Elemento>();
        List<Elemento> fila = new ArrayList<Elemento>();
        int referencia = 0, tolerancia = 0;
        for (Elemento e : porAltura) {
            if (fila.isEmpty()) {
                referencia = e.r.centerY();
                tolerancia = Math.max(8, e.r.height() / 2);
            } else if (Math.abs(e.r.centerY() - referencia) > tolerancia) {
                cerrarFila(fila, out);
                referencia = e.r.centerY();
                tolerancia = Math.max(8, e.r.height() / 2);
            }
            fila.add(e);
        }
        cerrarFila(fila, out);
        return out;
    }

    private static void cerrarFila(List<Elemento> fila, List<Elemento> out) {
        Collections.sort(fila, new Comparator<Elemento>() {
            @Override public int compare(Elemento a, Elemento b) {
                return Integer.compare(a.r.left, b.r.left);
            }
        });
        out.addAll(fila);
        fila.clear();
    }

    /** Palabras de acciones que gastan plata o cambian cosas: la tele pide confirmacion antes. */
    static boolean esSensible(String texto) {
        String t = Textos.normalizar(texto);
        if (t.isEmpty()) return false;
        for (String p : t.split(" ")) {
            if (p.startsWith("compra") || p.startsWith("alquil") || p.startsWith("rentar")
                    || p.startsWith("instalar") || p.equals("pagar") || p.equals("pago")
                    || p.startsWith("suscrib") || p.startsWith("suscrip") || p.startsWith("desinstal")
                    || p.startsWith("eliminar") || p.equals("buy") || p.equals("rent") || p.equals("install")
                    || p.equals("subscribe") || p.equals("purchase")) {
                return true;
            }
        }
        return false;
    }
}
