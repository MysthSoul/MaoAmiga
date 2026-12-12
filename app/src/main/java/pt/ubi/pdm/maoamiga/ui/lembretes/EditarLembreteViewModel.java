package pt.ubi.pdm.maoamiga.ui.lembretes;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import pt.ubi.pdm.maoamiga.data.entity.Lembrete;
import pt.ubi.pdm.maoamiga.data.entity.Lugar;
import pt.ubi.pdm.maoamiga.data.repository.LembreteRepository;
import pt.ubi.pdm.maoamiga.data.repository.LugarRepository;
import pt.ubi.pdm.maoamiga.data.repository.PerfilRepository;
import pt.ubi.pdm.maoamiga.remoto.ConversorRemoto;
import pt.ubi.pdm.maoamiga.remoto.CuidadorRepository;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

/**
 * Guarda o estado do formulário que não pertence a nenhuma View (data/hora escolhida,
 * lugar escolhido, lembrete original), para não se perder ao rodar o ecrã.
 * <p>
 * O mesmo formulário serve o cuidador ("modo cuidador"): aí o lembrete é lido e guardado no
 * Firestore do paciente em vez da Room deste telemóvel.
 */
public class EditarLembreteViewModel extends AndroidViewModel {

    private final LembreteRepository repositorio;
    private final LiveData<List<Lugar>> lugares;
    private final String nomePerfil;

    private Lembrete original;
    private boolean carregado;
    private long dataHora;
    private Long lugarSelecionado;
    private int categoria = Lembrete.CATEGORIA_MEDICACAO;
    /** Passo do assistente em que a pessoa está (1 = O quê, 2 = Quando, 3 = Confirmar). */
    private int passo = 1;
    /** Preenchido só no modo cuidador. */
    private String pacienteId;
    private CuidadorRepository repositorioCuidador;
    /**
     * Cuidador: os lugares que o paciente já usa mais os marcados no mapa. Não estão na Room deste
     * telemóvel, por isso recebem ids provisórios negativos (-1, -2...) só para o formulário.
     */
    private final MutableLiveData<List<Lugar>> lugaresDoPaciente = new MutableLiveData<>(new ArrayList<>());

    public EditarLembreteViewModel(@NonNull Application application) {
        super(application);
        repositorio = new LembreteRepository(application);
        lugares = new LugarRepository(application).obterTodos();
        nomePerfil = new PerfilRepository(application).getNome();
        dataHora = proximaHoraCerta();
    }

    /** Ex.: agora 14:20 → 15:00. */
    private static long proximaHoraCerta() {
        Calendar calendario = Calendar.getInstance();
        calendario.add(Calendar.HOUR_OF_DAY, 1);
        calendario.set(Calendar.MINUTE, 0);
        calendario.set(Calendar.SECOND, 0);
        calendario.set(Calendar.MILLISECOND, 0);
        return calendario.getTimeInMillis();
    }

    public LiveData<List<Lugar>> getLugares() {
        return isModoCuidador() ? lugaresDoPaciente : lugares;
    }

    public void configurarCuidador(String pacienteId) {
        this.pacienteId = pacienteId;
        if (repositorioCuidador == null) {
            repositorioCuidador = new CuidadorRepository();
            repositorioCuidador.obterLugaresDoPaciente(pacienteId, novos -> {
                List<Lugar> lista = new ArrayList<>(lugaresAtuais());
                for (Lugar lugar : novos) {
                    juntar(lista, lugar);
                }
                lugaresDoPaciente.setValue(lista);
            });
        }
    }

    /** Cuidador: um lugar marcado no mapa entra na lista e fica escolhido. */
    public void escolherLugarNovo(Lugar lugar) {
        List<Lugar> lista = new ArrayList<>(lugaresAtuais());
        lugarSelecionado = juntar(lista, lugar);
        lugaresDoPaciente.setValue(lista);
    }

    /** Junta o lugar à lista se ainda lá não estiver e devolve o id provisório com que fica. */
    private static long juntar(List<Lugar> lista, Lugar lugar) {
        for (Lugar existente : lista) {
            if (ConversorRemoto.mesmoLugar(existente, lugar)) {
                return existente.id;
            }
        }
        lugar.id = -(lista.size() + 1L);
        lista.add(lugar);
        return lugar.id;
    }

    private List<Lugar> lugaresAtuais() {
        List<Lugar> atuais = lugaresDoPaciente.getValue();
        return atuais != null ? atuais : new ArrayList<>();
    }

    private Lugar lugarDoPaciente(Long id) {
        for (Lugar lugar : lugaresAtuais()) {
            if (id != null && lugar.id == id) {
                return lugar;
            }
        }
        return null;
    }

    public boolean isModoCuidador() {
        return pacienteId != null;
    }

    public LiveData<Lembrete> carregar(long id) {
        return repositorio.obterPorId(id);
    }

    public LiveData<Lembrete> carregarDoPaciente(String idRemoto) {
        MutableLiveData<Lembrete> resultado = new MutableLiveData<>();
        repositorioCuidador.obterLembrete(pacienteId, idRemoto, remoto -> {
            if (remoto != null && remoto.lugar != null) {
                // O lugar do lembrete entra na lista para aparecer escolhido no formulário
                List<Lugar> lista = new ArrayList<>(lugaresAtuais());
                remoto.lembrete.lugarId = juntar(lista, remoto.lugar);
                lugaresDoPaciente.setValue(lista);
            }
            resultado.setValue(remoto == null ? null : remoto.lembrete);
        });
        return resultado;
    }

    public void guardar(Lembrete lembrete, Runnable aoTerminar) {
        if (isModoCuidador()) {
            // Fica guardado logo no Firestore deste telemóvel e segue para o paciente quando houver rede
            repositorioCuidador.guardarLembrete(pacienteId, lembrete, lugarDoPaciente(lembrete.lugarId));
            aoTerminar.run();
            return;
        }
        if (lembrete.id == 0) {
            lembrete.criadoPor = nomePerfil;
        }
        repositorio.guardar(lembrete, aoTerminar);
    }

    public void eliminar(Lembrete lembrete) {
        if (isModoCuidador()) {
            repositorioCuidador.eliminarLembrete(pacienteId, lembrete.idRemoto);
        } else {
            repositorio.eliminar(lembrete);
        }
    }

    public Lembrete getOriginal() {
        return original;
    }

    /** Recebe o lembrete lido da base de dados e copia os valores que não estão em Views. */
    public void definirOriginal(Lembrete lembrete) {
        original = lembrete;
        carregado = true;
        if (lembrete.porHora()) {
            dataHora = lembrete.dataHoraInicio;
        }
        lugarSelecionado = lembrete.lugarId;
        categoria = lembrete.categoria;
    }

    public boolean isCarregado() {
        return carregado;
    }

    public long getDataHora() {
        return dataHora;
    }

    public void setDataHora(long dataHora) {
        this.dataHora = dataHora;
    }

    public Long getLugarSelecionado() {
        return lugarSelecionado;
    }

    public void setLugarSelecionado(Long lugarSelecionado) {
        this.lugarSelecionado = lugarSelecionado;
    }

    public int getCategoria() {
        return categoria;
    }

    public void setCategoria(int categoria) {
        this.categoria = categoria;
    }

    public int getPasso() {
        return passo;
    }

    public void setPasso(int passo) {
        this.passo = passo;
    }
}
