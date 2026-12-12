package pt.ubi.pdm.maoamiga.ui.cuidador;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import pt.ubi.pdm.maoamiga.remoto.CaminhosFirestore;
import pt.ubi.pdm.maoamiga.remoto.CuidadorRepository;

import com.google.firebase.firestore.ListenerRegistration;

/**
 * Pedido de ligação do cuidador: envia o código e espera pela resposta do paciente.
 * Fica no ViewModel para a espera não se perder ao rodar o ecrã.
 */
public class LigarPacienteViewModel extends ViewModel {

    public enum Estado { INICIO, A_ENVIAR, A_ESPERA, ACEITE, RECUSADO, CANCELADO, NAO_EXISTE, EXPIRADO, SEM_INTERNET }

    private final CuidadorRepository repositorio = new CuidadorRepository();
    private final MutableLiveData<Estado> estado = new MutableLiveData<>(Estado.INICIO);
    private ListenerRegistration ouvinte;

    public LiveData<Estado> getEstado() {
        return estado;
    }

    /** @param codigo já validado (6 algarismos sem espaços) */
    public void ligar(String codigo) {
        estado.setValue(Estado.A_ENVIAR);
        repositorio.pedirLigacao(codigo, resultado -> {
            switch (resultado) {
                case PEDIDO_ENVIADO:
                    estado.setValue(Estado.A_ESPERA);
                    ouvirResposta(codigo);
                    break;
                case NAO_EXISTE:
                    estado.setValue(Estado.NAO_EXISTE);
                    break;
                case EXPIRADO:
                    estado.setValue(Estado.EXPIRADO);
                    break;
                default:
                    estado.setValue(Estado.SEM_INTERNET);
            }
        });
    }

    private void ouvirResposta(String codigo) {
        pararDeOuvir();
        ouvinte = repositorio.ouvirResposta(codigo, resposta -> {
            if (CaminhosFirestore.CODIGO_ACEITE.equals(resposta)) {
                estado.setValue(Estado.ACEITE);
            } else if (CaminhosFirestore.CODIGO_RECUSADO.equals(resposta)) {
                estado.setValue(Estado.RECUSADO);
            } else {
                // O paciente saiu do ecrã do código antes de responder
                estado.setValue(Estado.CANCELADO);
            }
            pararDeOuvir();
        });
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
    }
}
