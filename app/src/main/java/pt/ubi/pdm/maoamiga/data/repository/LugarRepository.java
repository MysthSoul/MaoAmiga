package pt.ubi.pdm.maoamiga.data.repository;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import androidx.lifecycle.LiveData;

import pt.ubi.pdm.maoamiga.alarmes.Agendador;
import pt.ubi.pdm.maoamiga.data.BaseDados;
import pt.ubi.pdm.maoamiga.data.dao.LembreteDao;
import pt.ubi.pdm.maoamiga.data.dao.LugarDao;
import pt.ubi.pdm.maoamiga.data.entity.Lembrete;
import pt.ubi.pdm.maoamiga.data.entity.Lugar;
import pt.ubi.pdm.maoamiga.util.Resposta;

import java.util.List;

public class LugarRepository {

    private final Context context;
    private final LugarDao dao;
    private final LembreteDao lembreteDao;
    private final Handler principal = new Handler(Looper.getMainLooper());

    public LugarRepository(Context context) {
        this.context = context.getApplicationContext();
        BaseDados db = BaseDados.obter(this.context);
        this.dao = db.lugarDao();
        this.lembreteDao = db.lembreteDao();
    }

    public LiveData<List<Lugar>> obterTodos() {
        return dao.obterTodos();
    }

    public LiveData<Lugar> obterPorId(long id) {
        return dao.obterPorId(id);
    }

    /**
     * Guarda o lugar se não houver outro com o mesmo nome.
     * O callback recebe true se guardou, false se o nome já existe.
     */
    public void guardar(Lugar lugar, Resposta<Boolean> resultado) {
        BaseDados.EXECUTOR.execute(() -> {
            boolean nomeRepetido = dao.contarComNomeSync(lugar.nome, lugar.id) > 0;
            if (!nomeRepetido) {
                if (lugar.id == 0) {
                    lugar.criadoEm = System.currentTimeMillis();
                    lugar.id = dao.inserir(lugar);
                } else {
                    dao.atualizar(lugar);
                    // As zonas de aviso dos lembretes deste lugar têm de seguir as novas coordenadas
                    for (Lembrete lembrete : lembreteDao.obterPorLugarSync(lugar.id)) {
                        Agendador.atualizar(context, lembrete);
                    }
                }
            }
            principal.post(() -> resultado.receber(!nomeRepetido));
        });
    }

    public void contarLembretes(long lugarId, Resposta<Integer> resultado) {
        BaseDados.EXECUTOR.execute(() -> {
            int total = dao.contarLembretesSync(lugarId);
            principal.post(() -> resultado.receber(total));
        });
    }

    /** Elimina o lugar; os lembretes associados são eliminados em cascata pelo Room. */
    public void eliminar(Lugar lugar) {
        BaseDados.EXECUTOR.execute(() -> {
            for (Lembrete lembrete : lembreteDao.obterPorLugarSync(lugar.id)) {
                Agendador.cancelar(context, lembrete.id);
            }
            dao.eliminar(lugar);
        });
    }
}
