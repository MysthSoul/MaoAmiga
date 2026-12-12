package pt.ubi.pdm.maoamiga.ui.inicio;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.Transformations;

import pt.ubi.pdm.maoamiga.data.entity.Lembrete;
import pt.ubi.pdm.maoamiga.data.entity.Lugar;
import pt.ubi.pdm.maoamiga.data.entity.Registo;
import pt.ubi.pdm.maoamiga.data.repository.LembreteRepository;
import pt.ubi.pdm.maoamiga.data.repository.LugarRepository;
import pt.ubi.pdm.maoamiga.data.repository.PerfilRepository;
import pt.ubi.pdm.maoamiga.data.repository.RegistoRepository;
import pt.ubi.pdm.maoamiga.dominio.AgendaDoDia;
import pt.ubi.pdm.maoamiga.dominio.Ocorrencia;

import java.util.List;

/**
 * Junta os lembretes e os registos de hoje numa AgendaDoDia, que o ecrã "Hoje" mostra.
 * Sempre que um deles muda na base de dados, a agenda é recalculada.
 */
public class InicioViewModel extends AndroidViewModel {

    private final RegistoRepository registos;
    private final PerfilRepository perfil;
    private final LiveData<List<Lugar>> lugares;
    private final MutableLiveData<Long> inicioDoDia = new MutableLiveData<>();
    private final MediatorLiveData<AgendaDoDia> agenda = new MediatorLiveData<>();

    private List<Lembrete> ultimosLembretes;
    private List<Registo> ultimosRegistos;

    public InicioViewModel(@NonNull Application application) {
        super(application);
        registos = new RegistoRepository(application);
        perfil = new PerfilRepository(application);
        lugares = new LugarRepository(application).obterTodos();

        LiveData<List<Lembrete>> lembretes = new LembreteRepository(application).obterTodos();
        // Quando o dia muda, passa a observar os registos do novo dia
        LiveData<List<Registo>> registosDoDia = Transformations.switchMap(inicioDoDia,
                inicio -> registos.obterEntre(inicio, AgendaDoDia.fimDoDia(inicio)));

        agenda.addSource(lembretes, lista -> {
            ultimosLembretes = lista;
            recalcular();
        });
        agenda.addSource(registosDoDia, lista -> {
            ultimosRegistos = lista;
            recalcular();
        });
        atualizarDia();
    }

    public LiveData<AgendaDoDia> getAgenda() {
        return agenda;
    }

    public LiveData<List<Lugar>> getLugares() {
        return lugares;
    }

    public String getNome() {
        return perfil.getNome();
    }

    /** Chamado ao voltar ao ecrã: se entretanto passou a meia-noite, mostra o novo dia. */
    public void atualizarDia() {
        long hoje = AgendaDoDia.inicioDoDia(System.currentTimeMillis());
        Long atual = inicioDoDia.getValue();
        if (atual == null || atual != hoje) {
            ultimosRegistos = null;
            inicioDoDia.setValue(hoje);
        } else {
            recalcular();
        }
    }

    public void responder(Ocorrencia ocorrencia, int estado) {
        long previsto = ocorrencia.porLocal() ? System.currentTimeMillis() : ocorrencia.instante;
        registos.responder(ocorrencia.lembrete.id, previsto, estado);
    }

    private void recalcular() {
        Long inicio = inicioDoDia.getValue();
        if (ultimosLembretes == null || ultimosRegistos == null || inicio == null) {
            return;
        }
        agenda.setValue(AgendaDoDia.calcular(ultimosLembretes, ultimosRegistos, inicio,
                AgendaDoDia.fimDoDia(inicio)));
    }
}
