package pt.ubi.pdm.maoamiga.ui.perfil;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;

import pt.ubi.pdm.maoamiga.data.model.RegistoComTitulo;
import pt.ubi.pdm.maoamiga.data.repository.RegistoRepository;

import java.util.List;

public class HistoricoViewModel extends AndroidViewModel {

    private final LiveData<List<RegistoComTitulo>> historico;

    public HistoricoViewModel(@NonNull Application application) {
        super(application);
        historico = new RegistoRepository(application).obterHistorico();
    }

    public LiveData<List<RegistoComTitulo>> getHistorico() {
        return historico;
    }
}
