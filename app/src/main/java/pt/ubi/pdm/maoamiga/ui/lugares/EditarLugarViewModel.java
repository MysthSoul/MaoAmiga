package pt.ubi.pdm.maoamiga.ui.lugares;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;

import pt.ubi.pdm.maoamiga.data.entity.Lugar;
import pt.ubi.pdm.maoamiga.data.repository.LugarRepository;
import pt.ubi.pdm.maoamiga.util.Resposta;

public class EditarLugarViewModel extends AndroidViewModel {

    private final LugarRepository repositorio;
    private Lugar original;
    private boolean carregado;
    /** Sítio escolhido (mapa, pesquisa ou GPS). Fica aqui para não se perder ao rodar o ecrã. */
    private Double latitude;
    private Double longitude;
    private String morada;

    public EditarLugarViewModel(@NonNull Application application) {
        super(application);
        repositorio = new LugarRepository(application);
    }

    public LiveData<Lugar> carregar(long id) {
        return repositorio.obterPorId(id);
    }

    /** O callback recebe false se já existir outro lugar com o mesmo nome. */
    public void guardar(Lugar lugar, Resposta<Boolean> resultado) {
        repositorio.guardar(lugar, resultado);
    }

    public void contarLembretes(Lugar lugar, Resposta<Integer> resultado) {
        repositorio.contarLembretes(lugar.id, resultado);
    }

    public void eliminar(Lugar lugar) {
        repositorio.eliminar(lugar);
    }

    public Lugar getOriginal() {
        return original;
    }

    public void definirOriginal(Lugar lugar) {
        original = lugar;
        carregado = true;
    }

    public boolean isCarregado() {
        return carregado;
    }

    public void escolherSitio(double latitude, double longitude, String morada) {
        this.latitude = latitude;
        this.longitude = longitude;
        this.morada = morada;
    }

    public void definirMorada(String morada) {
        this.morada = morada;
    }

    public boolean temSitio() {
        return latitude != null && longitude != null;
    }

    public Double getLatitude() {
        return latitude;
    }

    public Double getLongitude() {
        return longitude;
    }

    public String getMorada() {
        return morada;
    }
}
