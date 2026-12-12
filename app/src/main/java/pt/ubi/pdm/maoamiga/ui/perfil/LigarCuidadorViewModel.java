package pt.ubi.pdm.maoamiga.ui.perfil;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import pt.ubi.pdm.maoamiga.data.repository.PerfilRepository;
import pt.ubi.pdm.maoamiga.remoto.LigacaoPaciente;

import com.google.firebase.firestore.ListenerRegistration;

/**
 * Estado do ecrã "Ligar a um cuidador". O código é criado uma só vez (não muda ao rodar o ecrã)
 * e apagado quando se sai, porque só serve para uma ligação.
 */
public class LigarCuidadorViewModel extends AndroidViewModel {

    public enum Estado { A_CRIAR, A_ESPERA, SEM_INTERNET, LIGADO }

    private final LigacaoPaciente ligacao;
    private final MutableLiveData<Estado> estado = new MutableLiveData<>();
    private final MutableLiveData<String> codigo = new MutableLiveData<>();
    private final MutableLiveData<LigacaoPaciente.Pedido> pedido = new MutableLiveData<>();
    private ListenerRegistration ouvinte;
    private long expiraEm;

    public LigarCuidadorViewModel(@NonNull Application application) {
        super(application);
        ligacao = new LigacaoPaciente(application);
        criarCodigo();
    }

    public void criarCodigo() {
        estado.setValue(Estado.A_CRIAR);
        codigo.setValue(null);
        ligacao.criarCodigo(new PerfilRepository(getApplication()).getNome(), novo -> {
            if (novo == null) {
                estado.setValue(Estado.SEM_INTERNET);
                return;
            }
            expiraEm = System.currentTimeMillis() + LigacaoPaciente.VALIDADE_CODIGO_MS;
            codigo.setValue(novo);
            estado.setValue(Estado.A_ESPERA);
            ouvinte = ligacao.ouvirPedidos(novo, pedido::setValue);
        });
    }

    public LiveData<Estado> getEstado() {
        return estado;
    }

    public LiveData<String> getCodigo() {
        return codigo;
    }

    /** Um cuidador escreveu o código; fica null depois de a pessoa responder. */
    public LiveData<LigacaoPaciente.Pedido> getPedido() {
        return pedido;
    }

    public long getExpiraEm() {
        return expiraEm;
    }

    public void aceitar(LigacaoPaciente.Pedido escolhido) {
        pedido.setValue(null);
        ligacao.aceitar(escolhido, ok -> estado.setValue(ok ? Estado.LIGADO : Estado.SEM_INTERNET));
    }

    public void recusar(LigacaoPaciente.Pedido escolhido) {
        pedido.setValue(null);
        ligacao.recusar(escolhido);
        // O código recusado deixa de servir (o cuidador fica a saber): cria-se outro
        pararDeOuvir();
        criarCodigo();
    }

    private void pararDeOuvir() {
        if (ouvinte != null) {
            ouvinte.remove();
            ouvinte = null;
        }
    }

    @Override
    protected void onCleared() {
        pararDeOuvir();
        String atual = codigo.getValue();
        if (atual != null && estado.getValue() != Estado.LIGADO) {
            ligacao.apagarCodigo(atual);
        }
    }
}
