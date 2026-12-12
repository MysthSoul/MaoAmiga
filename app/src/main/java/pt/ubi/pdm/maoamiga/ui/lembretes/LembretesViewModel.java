package pt.ubi.pdm.maoamiga.ui.lembretes;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;
import androidx.lifecycle.MutableLiveData;

import pt.ubi.pdm.maoamiga.data.entity.Lembrete;
import pt.ubi.pdm.maoamiga.data.entity.Lugar;
import pt.ubi.pdm.maoamiga.data.repository.LembreteRepository;
import pt.ubi.pdm.maoamiga.data.repository.LugarRepository;
import pt.ubi.pdm.maoamiga.dominio.FiltroLembretes;

import java.util.List;

public class LembretesViewModel extends AndroidViewModel {

    private final LembreteRepository repositorio;
    private final LiveData<List<Lugar>> lugares;
    private final MutableLiveData<FiltroLembretes> filtro = new MutableLiveData<>(FiltroLembretes.TODOS);
    /** A lista já filtrada: muda quando mudam os lembretes ou o filtro escolhido. */
    private final MediatorLiveData<List<Lembrete>> lembretesFiltrados = new MediatorLiveData<>();
    private List<Lembrete> todos;

    public LembretesViewModel(@NonNull Application application) {
        super(application);
        repositorio = new LembreteRepository(application);
        lugares = new LugarRepository(application).obterTodos();
        lembretesFiltrados.addSource(repositorio.obterTodos(), lista -> {
            todos = lista;
            filtrar();
        });
        lembretesFiltrados.addSource(filtro, escolhido -> filtrar());
    }

    public LiveData<List<Lembrete>> getLembretes() {
        return lembretesFiltrados;
    }

    public void escolherFiltro(FiltroLembretes escolhido) {
        filtro.setValue(escolhido);
    }

    /** true se há lembretes, mas nenhum passa no filtro escolhido. */
    public boolean filtroEscondeTudo() {
        List<Lembrete> filtrados = lembretesFiltrados.getValue();
        return todos != null && !todos.isEmpty() && filtrados != null && filtrados.isEmpty();
    }

    private void filtrar() {
        FiltroLembretes escolhido = filtro.getValue();
        if (todos != null && escolhido != null) {
            lembretesFiltrados.setValue(escolhido.aplicar(todos));
        }
    }

    /** Para mostrar o nome do lugar nos lembretes por local. */
    public LiveData<List<Lugar>> getLugares() {
        return lugares;
    }

    public void definirAtivo(Lembrete lembrete, boolean ativo) {
        repositorio.definirAtivo(lembrete.id, ativo);
    }

    public void eliminar(Lembrete lembrete) {
        repositorio.eliminar(lembrete);
    }
}
