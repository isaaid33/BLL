/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package accesoBLL;

import accesoDAL.FlotaDAL;
import entidades.MovimientoFlota;
import java.util.*;

/**
 * Consulta de movimientos por placa usando Árbol Binario (requisito rúbrica).
 * Usa FlotaDAL para listar todos los movimientos y construir el índice.
 */
public class ConsultaMovimientosBLL {

    private final FlotaDAL flotaDAL;
    private Nodo raiz;

    public ConsultaMovimientosBLL(FlotaDAL flotaDAL) {
        this.flotaDAL = flotaDAL;
    }

    /** Carga TODOS los movimientos desde DAL y arma el árbol. Llamar al abrir la pantalla. */
    public void reconstruirIndice() {
        raiz = null; // limpia el árbol actual
        List<MovimientoFlota> todos = flotaDAL.listarTodos(); // usa tu FlotaDAL
        for (MovimientoFlota m : todos) {
            insertar(normalizar(m.getPlaca()), m);
        }
    }

    /** Inserta un nuevo movimiento (persiste + índice en memoria). */
    public void registrarMovimiento(MovimientoFlota m) {
        flotaDAL.guardarMovimiento(m);      // persiste usando tu método
        insertar(normalizar(m.getPlaca()), m); // agrega al árbol
    }

    /** Busca en O(altura del árbol). Devuelve lista (vacía si no hay). */
    public List<MovimientoFlota> buscarPorPlaca(String placa) {
        String key = normalizar(placa);
        Nodo n = raiz;
        while (n != null) {
            int cmp = key.compareTo(n.placa);
            if (cmp == 0) return new ArrayList<>(n.movs);
            n = (cmp < 0) ? n.izq : n.der;
        }
        return Collections.emptyList();
    }

    // ================== Árbol ==================
    private static class Nodo {
        String placa;
        List<MovimientoFlota> movs = new ArrayList<>();
        Nodo izq, der;
        Nodo(String placa, MovimientoFlota m) { this.placa = placa; this.movs.add(m); }
    }

    private void insertar(String key, MovimientoFlota m) {
        raiz = insertarRec(raiz, key, m);
    }

    private Nodo insertarRec(Nodo n, String key, MovimientoFlota m) {
        if (n == null) return new Nodo(key, m);
        int cmp = key.compareTo(n.placa);
        if (cmp == 0) n.movs.add(m);
        else if (cmp < 0) n.izq = insertarRec(n.izq, key, m);
        else n.der = insertarRec(n.der, key, m);
        return n;
    }

    private String normalizar(String p) {
        return (p == null) ? "" : p.trim().toUpperCase().replaceAll("\\s+", "");
    }
}

