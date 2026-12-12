package pt.ubi.pdm.maoamiga.util;

/**
 * Resposta de uma operação feita em segundo plano, entregue na thread principal.
 */
public interface Resposta<T> {
    void receber(T valor);
}
