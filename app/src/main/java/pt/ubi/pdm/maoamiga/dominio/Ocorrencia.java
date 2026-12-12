package pt.ubi.pdm.maoamiga.dominio;

import pt.ubi.pdm.maoamiga.data.entity.Lembrete;

/**
 * Uma vez concreta em que um lembrete toca (ex.: "Tomar Brufen" hoje às 14:00).
 * Os lembretes por local não têm hora: nesse caso "instante" é 0.
 */
public class Ocorrencia {

    public final Lembrete lembrete;
    public final long instante;
    public final boolean feita;

    public Ocorrencia(Lembrete lembrete, long instante, boolean feita) {
        this.lembrete = lembrete;
        this.instante = instante;
        this.feita = feita;
    }

    public boolean porLocal() {
        return lembrete.porLocal();
    }

    /** Já passou da hora e ainda não foi feita. */
    public boolean emAtraso(long agora) {
        return !feita && !porLocal() && instante <= agora;
    }
}
