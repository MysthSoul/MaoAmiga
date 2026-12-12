package pt.ubi.pdm.maoamiga.data.repository;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import pt.ubi.pdm.maoamiga.alarmes.Agendador;
import pt.ubi.pdm.maoamiga.data.BaseDados;
import pt.ubi.pdm.maoamiga.data.entity.Lembrete;
import pt.ubi.pdm.maoamiga.remoto.LigacaoPaciente;
import pt.ubi.pdm.maoamiga.util.Sessao;

/**
 * Operações sobre todos os dados da app de uma vez.
 */
public class DadosRepository {

    private final Context context;

    public DadosRepository(Context context) {
        this.context = context.getApplicationContext();
    }

    /** Cancela todos os avisos, desliga os cuidadores e apaga lembretes, lugares, histórico e perfil. */
    public void apagarTudo(Runnable aoTerminar) {
        BaseDados.EXECUTOR.execute(() -> {
            BaseDados db = BaseDados.obter(context);
            for (Lembrete lembrete : db.lembreteDao().obterAtivosSync()) {
                Agendador.cancelar(context, lembrete.id);
            }
            LigacaoPaciente.desligarTudo(context);
            db.clearAllTables();
            new PerfilRepository(context).apagar();
            Sessao.terminar();
            new Handler(Looper.getMainLooper()).post(aoTerminar);
        });
    }
}
