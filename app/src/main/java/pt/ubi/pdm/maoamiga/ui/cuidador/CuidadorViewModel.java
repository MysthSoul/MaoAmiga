package pt.ubi.pdm.maoamiga.ui.cuidador;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import pt.ubi.pdm.maoamiga.remoto.CuidadorRepository;

import com.google.firebase.firestore.ListenerRegistration;

import java.util.List;

/** Lista de pacientes do cuidador, em tempo real. */
public class CuidadorViewModel extends ViewModel {

    private final CuidadorRepository repositorio = new CuidadorRepository();
    private final MutableLiveData<List<CuidadorRepository.Paciente>> pacientes = new MutableLiveData<>();
    private final ListenerRegistration ouvinte;

    public CuidadorViewModel() {
        ouvinte = repositorio.ouvirPacientes(pacientes::setValue);
    }

    public LiveData<List<CuidadorRepository.Paciente>> getPacientes() {
        return pacientes;
    }

    public void deixarDeAcompanhar(String pacienteId) {
        repositorio.deixarDeAcompanhar(pacienteId);
    }

    @Override
    protected void onCleared() {
        if (ouvinte != null) {
            ouvinte.remove();
        }
    }
}
