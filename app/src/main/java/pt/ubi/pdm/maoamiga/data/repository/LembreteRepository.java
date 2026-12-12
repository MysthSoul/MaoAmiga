package pt.ubi.pdm.maoamiga.data.repository;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import androidx.lifecycle.LiveData;

import pt.ubi.pdm.maoamiga.alarmes.Agendador;
import pt.ubi.pdm.maoamiga.data.BaseDados;
import pt.ubi.pdm.maoamiga.data.dao.LembreteDao;
import pt.ubi.pdm.maoamiga.data.entity.Lembrete;
import pt.ubi.pdm.maoamiga.remoto.SincronizacaoPaciente;

import java.util.List;

/**
 * Ponto único de acesso aos lembretes para a interface.
 * Guarda na base de dados e mantém os avisos (alarmes e geofences) de acordo com o que fica guardado.
 * Se houver cuidador ligado, cada alteração também é enviada para ele (SincronizacaoPaciente).
 */
public class LembreteRepository {

    private final Context context;
    private final LembreteDao dao;
    private final Handler principal = new Handler(Looper.getMainLooper());

    public LembreteRepository(Context context) {
        this.context = context.getApplicationContext();
        this.dao = BaseDados.obter(this.context).lembreteDao();
    }

    public LiveData<List<Lembrete>> obterTodos() {
        return dao.obterTodos();
    }

    public LiveData<Lembrete> obterPorId(long id) {
        return dao.obterPorId(id);
    }

    /** Insere (id == 0) ou atualiza o lembrete e volta a agendar o aviso. */
    public void guardar(Lembrete lembrete, Runnable aoTerminar) {
        BaseDados.EXECUTOR.execute(() -> {
            long agora = System.currentTimeMillis();
            lembrete.atualizadoEm = agora;
            if (lembrete.id == 0) {
                lembrete.criadoEm = agora;
                SincronizacaoPaciente.prepararIdRemoto(lembrete);
                lembrete.id = dao.inserir(lembrete);
            } else {
                dao.atualizar(lembrete);
            }
            Agendador.atualizar(context, lembrete);
            SincronizacaoPaciente.enviarLembrete(context, lembrete);
            if (aoTerminar != null) {
                principal.post(aoTerminar);
            }
        });
    }

    public void definirAtivo(long id, boolean ativo) {
        BaseDados.EXECUTOR.execute(() -> {
            Lembrete lembrete = dao.obterPorIdSync(id);
            if (lembrete == null || lembrete.ativo == ativo) {
                return;
            }
            lembrete.ativo = ativo;
            lembrete.atualizadoEm = System.currentTimeMillis();
            dao.atualizar(lembrete);
            Agendador.atualizar(context, lembrete);
            SincronizacaoPaciente.enviarLembrete(context, lembrete);
        });
    }

    public void eliminar(Lembrete lembrete) {
        BaseDados.EXECUTOR.execute(() -> {
            Agendador.cancelar(context, lembrete.id);
            dao.eliminar(lembrete);
            SincronizacaoPaciente.eliminarLembrete(context, lembrete.idRemoto);
        });
    }
}
