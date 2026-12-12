package pt.ubi.pdm.maoamiga.ui.lugares;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;

import pt.ubi.pdm.maoamiga.data.entity.Lugar;
import pt.ubi.pdm.maoamiga.data.repository.LugarRepository;
import pt.ubi.pdm.maoamiga.util.Resposta;

import java.util.List;

public class LugaresViewModel extends AndroidViewModel {

    private final LugarRepository repositorio;
    private final LiveData<List<Lugar>> lugares;

    public LugaresViewModel(@NonNull Application application) {
        super(application);
        repositorio = new LugarRepository(application);
        lugares = repositorio.obterTodos();
    }

    public LiveData<List<Lugar>> getLugares() {
        return lugares;
    }

    public void contarLembretes(Lugar lugar, Resposta<Integer> resultado) {
        repositorio.contarLembretes(lugar.id, resultado);
    }

    public void eliminar(Lugar lugar) {
        repositorio.eliminar(lugar);
    }
}
