package pt.ubi.pdm.maoamiga.ui.entrada;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import pt.ubi.pdm.maoamiga.data.repository.PerfilRepository;
import pt.ubi.pdm.maoamiga.util.SegundoPlano;

public class EntrarViewModel extends AndroidViewModel {

    private final PerfilRepository perfil;
    private final MutableLiveData<PerfilRepository.ResultadoPin> resultado = new MutableLiveData<>();
    private final MutableLiveData<Boolean> aVerificar = new MutableLiveData<>(false);
    private boolean biometriaJaPedida;

    public EntrarViewModel(@NonNull Application application) {
        super(application);
        perfil = new PerfilRepository(application);
    }

    public String getNome() {
        return perfil.getNome();
    }

    public boolean isBiometriaAtiva() {
        return perfil.isBiometriaAtiva();
    }

    public LiveData<PerfilRepository.ResultadoPin> getResultado() {
        return resultado;
    }

    public LiveData<Boolean> getAVerificar() {
        return aVerificar;
    }

    /** O cálculo do hash é lento de propósito, por isso corre em segundo plano. */
    public void verificar(String pin) {
        aVerificar.setValue(true);
        SegundoPlano.executar(() -> perfil.verificarPin(pin, System.currentTimeMillis()), valor -> {
            aVerificar.setValue(false);
            resultado.setValue(valor);
        });
    }

    public void registarEntradaBiometrica() {
        perfil.registarSucesso();
    }

    /** O pedido automático de impressão digital só aparece uma vez (e não volta ao rodar o ecrã). */
    public boolean deveMostrarBiometriaAutomaticamente() {
        if (biometriaJaPedida) {
            return false;
        }
        biometriaJaPedida = true;
        return true;
    }
}
