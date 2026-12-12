package pt.ubi.pdm.maoamiga.ui.cuidador;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import pt.ubi.pdm.maoamiga.data.entity.Lembrete;
import pt.ubi.pdm.maoamiga.data.entity.Lugar;
import pt.ubi.pdm.maoamiga.data.entity.Registo;
import pt.ubi.pdm.maoamiga.dominio.AgendaDoDia;
import pt.ubi.pdm.maoamiga.remoto.ConversorRemoto;
import pt.ubi.pdm.maoamiga.remoto.CuidadorRepository;

import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.ListenerRegistration;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * O dia de um paciente visto pelo cuidador, em tempo real.
 *
 * Os documentos do Firestore são convertidos para as mesmas classes da Room (Lembrete, Registo,
 * Lugar), para reutilizar a AgendaDoDia e os adapters do lado do paciente. Como estes objetos não
 * vêm da Room, recebem ids locais provisórios (1, 2, 3...) só para os ligar entre si.
 * Os lembretes por local são só de consulta: dependem dos lugares guardados no telemóvel do paciente.
 */
public class PacienteViewModel extends ViewModel {

    /** Mesma ordem da lista do paciente: ativos primeiro, por hora antes de por local, por hora do dia. */
    private static final Comparator<Lembrete> ORDEM = Comparator
            .comparing((Lembrete l) -> !l.ativo)
            .thenComparingInt(l -> l.tipoGatilho)
            .thenComparingLong(l -> l.dataHoraInicio)
            .thenComparing(l -> l.titulo, String.CASE_INSENSITIVE_ORDER);

    private final CuidadorRepository repositorio = new CuidadorRepository();
    private final MutableLiveData<List<Lembrete>> lembretes = new MutableLiveData<>();
    private final MutableLiveData<List<Lugar>> lugares = new MutableLiveData<>();
    private final MutableLiveData<AgendaDoDia> agenda = new MutableLiveData<>();
    private final MutableLiveData<List<CuidadorRepository.Alerta>> alertas = new MutableLiveData<>();
    private final List<ListenerRegistration> ouvintes = new ArrayList<>();

    private String pacienteId;
    /** idRemoto → id provisório. Nunca é limpo, para cada lembrete manter o mesmo id nas listas. */
    private final Map<String, Long> idsLocais = new HashMap<>();
    private List<DocumentSnapshot> documentosRegistos = new ArrayList<>();

    /** Só começa a ouvir na primeira chamada (ao rodar o ecrã o ViewModel é o mesmo). */
    public void iniciar(String pacienteId) {
        if (this.pacienteId != null) {
            return;
        }
        this.pacienteId = pacienteId;
        long inicioDia = AgendaDoDia.inicioDoDia(System.currentTimeMillis());
        ouvintes.add(repositorio.ouvirLembretes(pacienteId, this::receberLembretes));
        ouvintes.add(repositorio.ouvirRegistosDesde(pacienteId, inicioDia, documentos -> {
            documentosRegistos = documentos;
            calcularAgenda();
        }));
        ouvintes.add(repositorio.ouvirAlertas(pacienteId, alertas::setValue));
    }

    private void receberLembretes(List<DocumentSnapshot> documentos) {
        List<Lembrete> lista = new ArrayList<>();
        List<Lugar> listaLugares = new ArrayList<>();
        for (DocumentSnapshot documento : documentos) {
            Map<String, Object> dados = documento.getData();
            if (dados == null || ConversorRemoto.eliminado(dados)) {
                continue;
            }
            Long id = idsLocais.get(documento.getId());
            if (id == null) {
                id = idsLocais.size() + 1L;
                idsLocais.put(documento.getId(), id);
            }
            Lembrete lembrete = ConversorRemoto.mapaParaLembrete(dados, documento.getId(), id);
            String nomeLugar = ConversorRemoto.nomeLugar(dados);
            if (lembrete.porLocal() && nomeLugar != null) {
                // Um "lugar" por lembrete, só com o nome: é o que os adapters precisam para o mostrar
                Lugar lugar = new Lugar();
                lugar.id = id;
                lugar.nome = nomeLugar;
                listaLugares.add(lugar);
                lembrete.lugarId = id;
            }
            lista.add(lembrete);
        }
        Collections.sort(lista, ORDEM);
        lugares.setValue(listaLugares);
        lembretes.setValue(lista);
        calcularAgenda();
    }

    private void calcularAgenda() {
        List<Lembrete> atuais = lembretes.getValue();
        if (atuais == null) {
            return;
        }
        List<Registo> registos = new ArrayList<>();
        for (DocumentSnapshot documento : documentosRegistos) {
            Map<String, Object> dados = documento.getData();
            Long idLocal = dados == null ? null : idsLocais.get(ConversorRemoto.idLembreteDoRegisto(dados));
            if (idLocal != null) {
                registos.add(ConversorRemoto.mapaParaRegisto(dados, idLocal));
            }
        }
        long agora = System.currentTimeMillis();
        agenda.setValue(AgendaDoDia.calcular(atuais, registos,
                AgendaDoDia.inicioDoDia(agora), AgendaDoDia.fimDoDia(agora)));
    }

    public LiveData<List<Lembrete>> getLembretes() {
        return lembretes;
    }

    public LiveData<List<Lugar>> getLugares() {
        return lugares;
    }

    public LiveData<AgendaDoDia> getAgenda() {
        return agenda;
    }

    public LiveData<List<CuidadorRepository.Alerta>> getAlertas() {
        return alertas;
    }

    public void definirAtivo(Lembrete lembrete, boolean ativo) {
        repositorio.definirAtivo(pacienteId, lembrete.idRemoto, ativo);
    }

    public void eliminar(Lembrete lembrete) {
        repositorio.eliminarLembrete(pacienteId, lembrete.idRemoto);
    }

    public void marcarVisto(CuidadorRepository.Alerta alerta) {
        repositorio.marcarAlertaVisto(pacienteId, alerta.id);
    }

    public void deixarDeAcompanhar() {
        repositorio.deixarDeAcompanhar(pacienteId);
    }

    @Override
    protected void onCleared() {
        for (ListenerRegistration ouvinte : ouvintes) {
            ouvinte.remove();
        }
    }
}
