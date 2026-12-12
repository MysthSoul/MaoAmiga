package pt.ubi.pdm.maoamiga.dominio;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertSame;

import pt.ubi.pdm.maoamiga.data.entity.Lembrete;

import org.junit.Test;

import java.util.Arrays;
import java.util.List;

public class FiltroLembretesTest {

    private static Lembrete lembrete(int categoria, int gatilho) {
        Lembrete l = new Lembrete();
        l.categoria = categoria;
        l.tipoGatilho = gatilho;
        return l;
    }

    private final Lembrete brufen = lembrete(Lembrete.CATEGORIA_MEDICACAO, Lembrete.GATILHO_HORA);
    private final Lembrete cardiologia = lembrete(Lembrete.CATEGORIA_CONSULTA, Lembrete.GATILHO_HORA);
    private final Lembrete receita = lembrete(Lembrete.CATEGORIA_COMPRAS, Lembrete.GATILHO_LOCAL);
    private final List<Lembrete> todos = Arrays.asList(brufen, cardiologia, receita);

    @Test
    public void todos_naoTiraNada() {
        assertEquals(3, FiltroLembretes.TODOS.aplicar(todos).size());
    }

    @Test
    public void cadaFiltro_ficaSoComOsSeus() {
        assertSame(brufen, FiltroLembretes.MEDICACAO.aplicar(todos).get(0));
        assertSame(cardiologia, FiltroLembretes.CONSULTAS.aplicar(todos).get(0));
        assertSame(receita, FiltroLembretes.LOCAIS.aplicar(todos).get(0));
        assertEquals(1, FiltroLembretes.LOCAIS.aplicar(todos).size());
    }

    @Test
    public void filtroLocal_dependeDoGatilhoENaoDaCategoria() {
        Lembrete medicacaoLocal = lembrete(Lembrete.CATEGORIA_MEDICACAO, Lembrete.GATILHO_LOCAL);
        Lembrete comprasHora = lembrete(Lembrete.CATEGORIA_COMPRAS, Lembrete.GATILHO_HORA);
        assertEquals(java.util.Collections.singletonList(medicacaoLocal),
                FiltroLembretes.LOCAIS.aplicar(Arrays.asList(medicacaoLocal, comprasHora)));
    }

    @Test
    public void filtrar_naoAlteraListaOriginal() {
        java.util.List<Lembrete> lista = new java.util.ArrayList<>(todos);
        FiltroLembretes.MEDICACAO.aplicar(lista).clear();
        assertEquals(todos, lista);
    }
}
