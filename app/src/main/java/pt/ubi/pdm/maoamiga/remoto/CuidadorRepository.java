package pt.ubi.pdm.maoamiga.remoto;

import android.util.Log;

import pt.ubi.pdm.maoamiga.data.entity.Lembrete;
import pt.ubi.pdm.maoamiga.data.entity.Lugar;
import pt.ubi.pdm.maoamiga.util.Resposta;

import com.google.firebase.Timestamp;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.Query;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Lado do cuidador: lê os pacientes que acompanha e altera os lembretes deles no Firestore.
 * As alterações chegam ao telemóvel do paciente pela SincronizacaoPaciente.
 * <p>
 * Os métodos "ouvir..." recebem dados em tempo real até a ListenerRegistration ser removida
 * (o ViewModel remove-as em onCleared).
 */
public class CuidadorRepository {

    private static final String TAG = "CuidadorRepository";

    /** Paciente na lista do cuidador. */
    public static final class Paciente {
        public final String id;
        public final String nome;

        public Paciente(String id, String nome) {
            this.id = id;
            this.nome = nome;
        }
    }

    /** Lembrete sem resposta, a mostrar ao cuidador. */
    public static final class Alerta {
        public final String id;
        public final String titulo;
        public final long previsto;

        public Alerta(String id, String titulo, long previsto) {
            this.id = id;
            this.titulo = titulo;
            this.previsto = previsto;
        }
    }

    /** Um lembrete do paciente com o lugar copiado dentro dele (null nos lembretes por hora). */
    public static final class LembreteRemoto {
        public final Lembrete lembrete;
        public final Lugar lugar;

        LembreteRemoto(Lembrete lembrete, Lugar lugar) {
            this.lembrete = lembrete;
            this.lugar = lugar;
        }
    }

    /** Resultado de escrever um código de ligação. */
    public enum ResultadoCodigo { PEDIDO_ENVIADO, NAO_EXISTE, EXPIRADO, SEM_INTERNET }

    private final String uid = ContaCuidador.uidCuidador();

    public static Query consultaPacientes(String uidCuidador) {
        return CaminhosFirestore.bd().collection(CaminhosFirestore.PACIENTES)
                .whereArrayContains(CaminhosFirestore.CUIDADORES, uidCuidador);
    }

    // ---------- Pacientes ----------

    public ListenerRegistration ouvirPacientes(Resposta<List<Paciente>> resposta) {
        if (uid == null) {
            resposta.receber(new ArrayList<>());
            return null;
        }
        return consultaPacientes(uid).addSnapshotListener((resultado, erro) -> {
            if (resultado == null) {
                Log.w(TAG, "Pacientes indisponíveis", erro);
                return;
            }
            List<Paciente> pacientes = new ArrayList<>();
            for (DocumentSnapshot documento : resultado.getDocuments()) {
                String nome = documento.getString(CaminhosFirestore.NOME);
                pacientes.add(new Paciente(documento.getId(), nome == null ? "" : nome));
            }
            resposta.receber(pacientes);
        });
    }

    /** Ligação: o cuidador escreve o código e fica à espera que o paciente aceite. */
    public void pedirLigacao(String codigo, Resposta<ResultadoCodigo> resposta) {
        CaminhosFirestore.codigo(codigo).get()
                .addOnSuccessListener(documento -> {
                    if (!documento.exists()
                            || !CaminhosFirestore.CODIGO_ABERTO.equals(documento.getString(CaminhosFirestore.ESTADO_CODIGO))) {
                        resposta.receber(ResultadoCodigo.NAO_EXISTE);
                        return;
                    }
                    Timestamp expira = documento.getTimestamp(CaminhosFirestore.EXPIRA_EM);
                    if (expira == null || expira.toDate().getTime() < System.currentTimeMillis()) {
                        resposta.receber(ResultadoCodigo.EXPIRADO);
                        return;
                    }
                    Map<String, Object> pedido = new HashMap<>();
                    pedido.put(CaminhosFirestore.ESTADO_CODIGO, CaminhosFirestore.CODIGO_PEDIDO);
                    pedido.put(CaminhosFirestore.CUIDADOR_UID, uid);
                    pedido.put(CaminhosFirestore.CUIDADOR_NOME, ContaCuidador.nomeCuidador());
                    documento.getReference().update(pedido)
                            .addOnSuccessListener(v -> resposta.receber(ResultadoCodigo.PEDIDO_ENVIADO))
                            .addOnFailureListener(e -> resposta.receber(ResultadoCodigo.EXPIRADO));
                })
                .addOnFailureListener(e -> resposta.receber(ResultadoCodigo.SEM_INTERNET));
    }

    /** Recebe o estado do código: CODIGO_ACEITE ou CODIGO_RECUSADO (ou null se o código desapareceu). */
    public ListenerRegistration ouvirResposta(String codigo, Resposta<String> resposta) {
        return CaminhosFirestore.codigo(codigo).addSnapshotListener((documento, erro) -> {
            if (documento == null) {
                return;
            }
            String estado = documento.exists() ? documento.getString(CaminhosFirestore.ESTADO_CODIGO) : null;
            if (!CaminhosFirestore.CODIGO_PEDIDO.equals(estado)) {
                resposta.receber(estado);
            }
        });
    }

    /** Não espera pelo servidor: sem rede, a alteração é enviada quando a ligação voltar. */
    public void deixarDeAcompanhar(String pacienteId) {
        Map<String, Object> alteracao = new HashMap<>();
        alteracao.put(CaminhosFirestore.CUIDADORES, FieldValue.arrayRemove(uid));
        alteracao.put(CaminhosFirestore.NOMES_CUIDADORES + "." + uid, FieldValue.delete());
        CaminhosFirestore.paciente(pacienteId).update(alteracao)
                .addOnFailureListener(e -> Log.w(TAG, "Ligação não removida", e));
    }

    // ---------- Dados de um paciente ----------

    public ListenerRegistration ouvirLembretes(String pacienteId, Resposta<List<DocumentSnapshot>> resposta) {
        return CaminhosFirestore.lembretes(pacienteId).addSnapshotListener((resultado, erro) -> {
            if (resultado != null) {
                resposta.receber(resultado.getDocuments());
            }
        });
    }

    public ListenerRegistration ouvirRegistosDesde(String pacienteId, long inicio,
                                                   Resposta<List<DocumentSnapshot>> resposta) {
        return CaminhosFirestore.registos(pacienteId)
                .whereGreaterThanOrEqualTo(ConversorRemoto.PREVISTO, inicio)
                .addSnapshotListener((resultado, erro) -> {
                    if (resultado != null) {
                        resposta.receber(resultado.getDocuments());
                    }
                });
    }

    public ListenerRegistration ouvirAlertas(String pacienteId, Resposta<List<Alerta>> resposta) {
        return CaminhosFirestore.alertas(pacienteId)
                .whereEqualTo(ConversorRemoto.VISTO, false)
                .addSnapshotListener((resultado, erro) -> {
                    if (resultado == null) {
                        return;
                    }
                    List<Alerta> alertas = new ArrayList<>();
                    for (DocumentSnapshot documento : resultado.getDocuments()) {
                        Long previsto = documento.getLong(ConversorRemoto.PREVISTO);
                        alertas.add(new Alerta(documento.getId(), documento.getString(ConversorRemoto.TITULO),
                                previsto == null ? 0 : previsto));
                    }
                    alertas.sort((a, b) -> Long.compare(b.previsto, a.previsto));
                    resposta.receber(alertas);
                });
    }

    public void marcarAlertaVisto(String pacienteId, String alertaId) {
        CaminhosFirestore.alertas(pacienteId).document(alertaId).update(ConversorRemoto.VISTO, true);
    }

    // ---------- Alterar lembretes do paciente ----------

    /** Lê um lembrete do paciente para editar. O callback recebe null se já não existir ou sem rede. */
    public void obterLembrete(String pacienteId, String idRemoto, Resposta<LembreteRemoto> resposta) {
        CaminhosFirestore.lembretes(pacienteId).document(idRemoto).get()
                .addOnSuccessListener(documento -> {
                    Map<String, Object> dados = documento.getData();
                    resposta.receber(dados == null || ConversorRemoto.eliminado(dados) ? null
                            : new LembreteRemoto(ConversorRemoto.mapaParaLembrete(dados, idRemoto, 0),
                                    ConversorRemoto.lerLugar(dados)));
                })
                .addOnFailureListener(e -> resposta.receber(null));
    }

    /**
     * Os lugares que o paciente já usa (copiados nos lembretes por local), sem repetidos, para o
     * cuidador os poder escolher sem os marcar outra vez no mapa. Sem rede, a lista vem vazia.
     */
    public void obterLugaresDoPaciente(String pacienteId, Resposta<List<Lugar>> resposta) {
        CaminhosFirestore.lembretes(pacienteId).get()
                .addOnSuccessListener(resultado -> {
                    List<Lugar> lugares = new ArrayList<>();
                    for (DocumentSnapshot documento : resultado.getDocuments()) {
                        Map<String, Object> dados = documento.getData();
                        Lugar lugar = dados == null || ConversorRemoto.eliminado(dados) ? null
                                : ConversorRemoto.lerLugar(dados);
                        if (lugar != null && !contem(lugares, lugar)) {
                            lugares.add(lugar);
                        }
                    }
                    resposta.receber(lugares);
                })
                .addOnFailureListener(e -> resposta.receber(new ArrayList<>()));
    }

    public static boolean contem(List<Lugar> lugares, Lugar procurado) {
        for (Lugar lugar : lugares) {
            if (ConversorRemoto.mesmoLugar(lugar, procurado)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Cria (idRemoto == null) ou altera um lembrete do paciente. Nos lembretes por local o lugar vai
     * copiado no documento; o telemóvel do paciente cria-o nos seus lugares se ainda não existir.
     * Não espera pelo servidor: sem rede, o Firestore guarda a alteração e envia-a mais tarde.
     */
    public void guardarLembrete(String pacienteId, Lembrete lembrete, Lugar lugar) {
        long agora = System.currentTimeMillis();
        if (lembrete.idRemoto == null) {
            lembrete.idRemoto = UUID.randomUUID().toString();
            lembrete.criadoEm = agora;
            lembrete.criadoPor = ContaCuidador.nomeCuidador();
        }
        lembrete.atualizadoEm = agora;
        CaminhosFirestore.lembretes(pacienteId).document(lembrete.idRemoto)
                .set(ConversorRemoto.lembreteParaMapa(lembrete, lembrete.porLocal() ? lugar : null,
                        ConversorRemoto.AUTOR_CUIDADOR))
                .addOnFailureListener(e -> Log.w(TAG, "Lembrete não guardado", e));
    }

    public void definirAtivo(String pacienteId, String idRemoto, boolean ativo) {
        alterar(pacienteId, idRemoto, ConversorRemoto.ATIVO, ativo);
    }

    /** Não apaga o documento: marca-o, para o telemóvel do paciente saber que tem de o apagar. */
    public void eliminarLembrete(String pacienteId, String idRemoto) {
        alterar(pacienteId, idRemoto, ConversorRemoto.ELIMINADO, true);
    }

    private void alterar(String pacienteId, String idRemoto, String campo, Object valor) {
        Map<String, Object> alteracao = new HashMap<>();
        alteracao.put(campo, valor);
        alteracao.put(ConversorRemoto.ATUALIZADO_EM, System.currentTimeMillis());
        alteracao.put(ConversorRemoto.ALTERADO_POR, ConversorRemoto.AUTOR_CUIDADOR);
        CaminhosFirestore.lembretes(pacienteId).document(idRemoto).update(alteracao)
                .addOnFailureListener(e -> Log.w(TAG, "Alteração não guardada", e));
    }
}
