package com.asistentetv.tele;

import android.content.Context;
import android.os.Build;

import com.asistentetv.nucleo.Comando;
import com.asistentetv.nucleo.Protocolo;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.SocketTimeoutException;
import java.nio.charset.StandardCharsets;

/**
 * Recibe las ordenes del celular por la red de casa. TCP para los mensajes y UDP para que el celular
 * encuentre la tele sin escribir ninguna IP. Un solo celular conectado a la vez.
 * Los avisos llegan en hilos propios: quien escucha se encarga de pasar al hilo que necesite.
 */
class Servidor {

    interface Oyente {
        void comando(Comando c);
        void escuchando(boolean si);
        void texto(String t);
        void pedirCodigo(String codigo);
        void emparejado();
        void clienteConectado(String nombre);
        void clienteDesconectado();
    }

    private final Context contexto;
    private final Oyente oyente;
    private volatile boolean activo;
    private ServerSocket servidor;
    private DatagramSocket udp;
    private volatile Cliente cliente;

    Servidor(Context c, Oyente o) {
        contexto = c.getApplicationContext();
        oyente = o;
    }

    synchronized void iniciar() {
        if (activo) return;
        activo = true;
        hilo("tcp", new Runnable() { @Override public void run() { aceptar(); } });
        hilo("udp", new Runnable() { @Override public void run() { responderBusquedas(); } });
    }

    synchronized void detener() {
        activo = false;
        try { if (servidor != null) servidor.close(); } catch (Exception e) { /* nada */ }
        try { if (udp != null) udp.close(); } catch (Exception e) { /* nada */ }
        Cliente c = cliente;
        if (c != null) c.cerrar();
    }

    void enviar(String linea) {
        Cliente c = cliente;
        if (c != null) c.enviar(linea);
    }

    boolean hayCliente() {
        Cliente c = cliente;
        return c != null && c.autorizado;
    }

    private void hilo(String nombre, Runnable r) {
        Thread t = new Thread(r, nombre);
        t.setDaemon(true);
        t.start();
    }

    private void aceptar() {
        while (activo) {
            try {
                servidor = new ServerSocket();
                servidor.setReuseAddress(true);
                servidor.bind(new java.net.InetSocketAddress(Protocolo.PUERTO_TCP));
                while (activo) {
                    final Socket s = servidor.accept();
                    final Cliente nuevo = new Cliente(s);
                    Cliente viejo = cliente;
                    cliente = nuevo;
                    if (viejo != null) viejo.cerrar();
                    hilo("cliente", new Runnable() { @Override public void run() { nuevo.atender(); } });
                }
            } catch (Exception e) {
                try { if (servidor != null) servidor.close(); } catch (Exception x) { /* nada */ }
                if (activo) {
                    try { Thread.sleep(2000); } catch (InterruptedException i) { return; }
                }
            }
        }
    }

    private void responderBusquedas() {
        while (activo) {
            try {
                udp = new DatagramSocket(null);
                udp.setReuseAddress(true);
                udp.bind(new java.net.InetSocketAddress(Protocolo.PUERTO_UDP));
                byte[] buf = new byte[256];
                while (activo) {
                    DatagramPacket p = new DatagramPacket(buf, buf.length);
                    udp.receive(p);
                    String t = new String(p.getData(), 0, p.getLength(), StandardCharsets.UTF_8).trim();
                    if (Protocolo.BUSCAR_TELE.equals(t)) {
                        String nombre = Build.MODEL == null ? "Tele" : Build.MODEL;
                        byte[] r = Protocolo.linea(Protocolo.RESPUESTA_TELE, nombre,
                                String.valueOf(Protocolo.PUERTO_TCP)).getBytes(StandardCharsets.UTF_8);
                        udp.send(new DatagramPacket(r, r.length, p.getAddress(), p.getPort()));
                    }
                }
            } catch (Exception e) {
                try { if (udp != null) udp.close(); } catch (Exception x) { /* nada */ }
                if (activo) {
                    try { Thread.sleep(2000); } catch (InterruptedException i) { return; }
                }
            }
        }
    }

    private class Cliente {
        final Socket socket;
        volatile boolean autorizado;
        volatile OutputStream salida;
        String nombre = "Celular";

        Cliente(Socket s) { socket = s; }

        void cerrar() {
            try { socket.close(); } catch (Exception e) { /* nada */ }
        }

        synchronized void enviar(String linea) {
            try {
                OutputStream o = salida;
                if (o == null) return;
                o.write((linea + "\n").getBytes(StandardCharsets.UTF_8));
                o.flush();
            } catch (Exception e) {
                cerrar();
            }
        }

        void atender() {
            try {
                socket.setTcpNoDelay(true);
                socket.setSoTimeout(30000);
                salida = socket.getOutputStream();
                BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
                while (activo) {
                    String linea;
                    try {
                        linea = in.readLine();
                    } catch (SocketTimeoutException e) {
                        break; // el celular manda PING cada pocos segundos: si no, esta caido
                    }
                    if (linea == null) break;
                    procesar(Protocolo.partir(linea));
                }
            } catch (Exception e) {
                // la conexion se corto
            } finally {
                cerrar();
                boolean eraElActual = cliente == this;
                if (eraElActual) cliente = null;
                if (autorizado && eraElActual) oyente.clienteDesconectado();
                autorizado = false;
            }
        }

        private void procesar(String[] f) {
            String tipo = f[0];
            if (Protocolo.PING.equals(tipo)) {
                enviar(Protocolo.PONG);
                return;
            }
            if (Protocolo.HOLA.equals(tipo)) {
                nombre = f.length > 2 && !f[2].isEmpty() ? f[2] : "Celular";
                if (f.length > 1 && Emparejamiento.tokenValido(contexto, f[1])) {
                    autorizar();
                } else {
                    autorizado = false;
                    enviar(Protocolo.PEDIR_CODIGO);
                    oyente.pedirCodigo(Emparejamiento.codigo(contexto));
                }
                return;
            }
            if (Protocolo.CODIGO.equals(tipo)) {
                String token = Emparejamiento.probar(contexto, f.length > 1 ? f[1] : "");
                if (token == null) {
                    enviar(Protocolo.CODIGO_MAL);
                    oyente.pedirCodigo(Emparejamiento.codigo(contexto));
                } else {
                    enviar(Protocolo.linea(Protocolo.EMPAREJADO, token));
                    oyente.emparejado();
                    autorizar();
                }
                return;
            }
            if (!autorizado) return;
            if (Protocolo.CMD.equals(tipo)) {
                Comando c = Protocolo.decodificar(f);
                if (c != null) oyente.comando(c);
            } else if (Protocolo.ESCUCHANDO.equals(tipo)) {
                oyente.escuchando(f.length > 1 && "1".equals(f[1]));
            } else if (Protocolo.TEXTO.equals(tipo)) {
                oyente.texto(f.length > 1 ? f[1] : "");
            }
        }

        private void autorizar() {
            autorizado = true;
            enviar(Protocolo.OK);
            oyente.clienteConectado(nombre);
        }
    }
}
