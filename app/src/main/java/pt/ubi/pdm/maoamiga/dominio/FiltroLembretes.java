package pt.ubi.pdm.maoamiga.dominio;

import pt.ubi.pdm.maoamiga.data.entity.Lembrete;

import java.util.ArrayList;
import java.util.List;

/**
 * Filtros da lista de Lembretes (Todos, Medicação, Consultas, Locais).
 */
public enum FiltroLembretes {
    TODOS,
    MEDICACAO,
    CONSULTAS,
    LOCAIS;

    public boolean aceita(Lembrete lembrete) {
        switch (this) {
            case MEDICACAO:
                return lembrete.categoria == Lembrete.CATEGORIA_MEDICACAO;
            case CONSULTAS:
                return lembrete.categoria == Lembrete.CATEGORIA_CONSULTA;
            case LOCAIS:
                return lembrete.porLocal();
            case TODOS:
            default:
                return true;
        }
    }

    public List<Lembrete> aplicar(List<Lembrete> lembretes) {
        List<Lembrete> resultado = new ArrayList<>();
        for (Lembrete lembrete : lembretes) {
            if (aceita(lembrete)) {
                resultado.add(lembrete);
            }
        }
        return resultado;
    }
}
