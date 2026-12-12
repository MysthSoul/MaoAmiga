package pt.ubi.pdm.maoamiga.ui.perfil;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import pt.ubi.pdm.maoamiga.data.repository.DadosRepository;
import pt.ubi.pdm.maoamiga.data.repository.PerfilRepository;
import pt.ubi.pdm.maoamiga.remoto.LigacaoPaciente;
import pt.ubi.pdm.maoamiga.util.Sessao;

import com.google.firebase.firestore.ListenerRegistration;

import java.util.ArrayList;
import java.util.List;

public class PerfilViewModel extends AndroidViewModel {

    private final PerfilRepository perfil;
    private final MutableLiveData<String> nome = new MutableLiveData<>();
    private final LigacaoPaciente ligacao;
    private final MutableLiveData<List<LigacaoPaciente.Cuidador>> cuidadores = new MutableLiveData<>(new ArrayList<>());
    private ListenerRegistration ouvinteCuidadores;

    public PerfilViewModel(@NonNull Application application) {
        super(application);
        perfil = new PerfilRepository(application);
        nome.setValue(perfil.getNome());
        ligacao = new LigacaoPaciente(application);
    }

    public LiveData<String> getNome() {
        return nome;
    }

    public void alterarNome(String novoNome) {
        perfil.alterarNome(novoNome);
        nome.setValue(perfil.getNome());
    }

    public boolean isBiometriaAtiva() {
        return perfil.isBiometriaAtiva();
    }

    public void definirBiometria(boolean ativa) {
        perfil.definirBiometria(ativa);
    }

    public void terminarSessao() {
        Sessao.terminar();
    }

    public void apagarTudo(Runnable aoTerminar) {
        new DadosRepository(getApplication()).apagarTudo(aoTerminar);
    }

    public LiveData<List<LigacaoPaciente.Cuidador>> getCuidadores() {
        return cuidadores;
    }

    /** Chamado sempre que o ecrã aparece: depois da primeira ligação já há conta para ouvir. */
    public void ouvirCuidadores() {
        if (ouvinteCuidadores == null) {
            ouvinteCuidadores = ligacao.ouvirCuidadores(cuidadores::setValue);
        }
    }

    public void removerCuidador(LigacaoPaciente.Cuidador cuidador) {
        ligacao.removerCuidador(cuidador);
    }

    @Override
    protected void onCleared() {
        if (ouvinteCuidadores != null) {
            ouvinteCuidadores.remove();
        }
    }
}
