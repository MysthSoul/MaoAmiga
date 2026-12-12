package pt.ubi.pdm.maoamiga.data.repository;

import android.content.Context;

import androidx.annotation.WorkerThread;
import androidx.lifecycle.LiveData;

import pt.ubi.pdm.maoamiga.alarmes.Agendador;
import pt.ubi.pdm.maoamiga.alarmes.GestorAlarmes;
import pt.ubi.pdm.maoamiga.alarmes.Notificacoes;
import pt.ubi.pdm.maoamiga.data.BaseDados;
import pt.ubi.pdm.maoamiga.data.entity.Lembrete;
import pt.ubi.pdm.maoamiga.data.entity.Registo;
import pt.ubi.pdm.maoamiga.data.model.RegistoComTitulo;
import pt.ubi.pdm.maoamiga.remoto.SincronizacaoPaciente;

import java.util.List;

/**
 * Respostas aos lembretes ("Já tomei" / "Adiar") e histórico.
 * A mesma lógica serve a notificação, o ecrã de alarme e o ecrã "Hoje".
 */
public class RegistoRepository {

    private static final int LIMITE_HISTORICO = 200;

    private final Context context;
    private final BaseDados db;

    public RegistoRepository(Context context) {
        this.context = context.getApplicationContext();
        this.db = BaseDados.obter(this.context);
    }

    public LiveData<List<Registo>> obterEntre(long inicio, long fim) {
        return db.registoDao().obterEntre(inicio, fim);
    }

    public LiveData<List<RegistoComTitulo>> obterHistorico() {
        return db.registoDao().obterHistorico(LIMITE_HISTORICO);
    }

    /** Versão assíncrona, para chamar a partir da interface. */
    public void responder(long lembreteId, long previsto, int estado) {
        BaseDados.EXECUTOR.execute(() -> responderSync(lembreteId, previsto, estado));
    }

    /**
     * Guarda a resposta a uma ocorrência e trata as consequências:
     * "feito" conclui os lembretes que não se repetem; "adiado" volta a avisar daqui a uns minutos.
     */
    @WorkerThread
    public void responderSync(long lembreteId, long previsto, int estado) {
        Notificacoes.cancelar(context, lembreteId);
        Lembrete lembrete = db.lembreteDao().obterPorIdSync(lembreteId);
        if (lembrete == null) {
            return;
        }
        if (estado == Registo.ESTADO_FEITO) {
            // Evita contar duas vezes a mesma ocorrência (ex.: carregar na notificação e no ecrã Hoje)
            if (db.registoDao().contarFeitosSync(lembreteId, previsto) > 0) {
                return;
            }
            if (concluiDepoisDeFeito(lembrete)) {
                lembrete.ativo = false;
                lembrete.atualizadoEm = System.currentTimeMillis();
                db.lembreteDao().atualizar(lembrete);
                Agendador.cancelar(context, lembreteId);
                SincronizacaoPaciente.enviarLembrete(context, lembrete);
            }
        } else if (estado == Registo.ESTADO_ADIADO) {
            GestorAlarmes.adiar(context, lembrete, previsto);
        }

        Registo registo = new Registo();
        registo.lembreteId = lembreteId;
        registo.dataHoraPrevista = previsto;
        registo.estado = estado;
        registo.dataHoraResposta = System.currentTimeMillis();
        db.registoDao().inserir(registo);
        SincronizacaoPaciente.enviarRegisto(context, registo, lembrete);
    }

    /**
     * Lembretes "uma vez" (por hora) e "só uma vez" (por local) são tarefas únicas: depois de feitas
     * deixam de avisar. Os por local "sempre que lá passar" continuam ativos.
     */
    private static boolean concluiDepoisDeFeito(Lembrete lembrete) {
        return lembrete.repeticao == Lembrete.REPETE_NUNCA;
    }
}
