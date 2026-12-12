package pt.ubi.pdm.maoamiga.remoto;

import android.content.Context;
import android.util.Log;

import pt.ubi.pdm.maoamiga.data.BaseDados;
import pt.ubi.pdm.maoamiga.util.Resposta;

import com.google.firebase.Timestamp;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.SetOptions;
import com.google.firebase.firestore.WriteBatch;

import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * Lado do paciente: ligar e desligar cuidadores.
 * <p>
 * O paciente não cria conta com email: na primeira ligação a app entra no Firebase com uma conta
 * anónima, que fica guardada no telemóvel. A ligação é feita com um código de 6 algarismos
 * (também mostrado em QR) que dura 10 minutos; o cuidador escreve-o e o paciente tem de aceitar.
 */
public class LigacaoPaciente {

    private static final String TAG = "LigacaoPaciente";
    public static final long VALIDADE_CODIGO_MS = TimeUnit.MINUTES.toMillis(10);
    private static final SecureRandom ALEATORIO = new SecureRandom();

    /** Um cuidador já ligado. */
    public static final class Cuidador {
        public final String uid;
        public final String nome;

        public Cuidador(String uid, String nome) {
            this.uid = uid;
            this.nome = nome;
        }
    }

    /** Um cuidador que escreveu o código e espera que o paciente aceite. */
    public static final class Pedido {
        public final String codigo;
        public final String uidCuidador;
        public final String nomeCuidador;

        Pedido(String codigo, String uidCuidador, String nomeCuidador) {
            this.codigo = codigo;
            this.uidCuidador = uidCuidador;
            this.nomeCuidador = nomeCuidador;
        }
    }

    private final Context context;

    public LigacaoPaciente(Context context) {
        this.context = context.getApplicationContext();
    }

    /** Entra com a conta anónima (só na primeira vez). O callback recebe o uid, ou null sem rede. */
    private void garantirConta(Resposta<String> resposta) {
        FirebaseUser atual = CaminhosFirestore.utilizador();
        if (atual != null) {
            resposta.receber(atual.getUid());
            return;
        }
        FirebaseAuth.getInstance().signInAnonymously()
                .addOnSuccessListener(r -> resposta.receber(r.getUser() == null ? null : r.getUser().getUid()))
                .addOnFailureListener(e -> {
                    Log.w(TAG, "Sem conta anónima", e);
                    resposta.receber(null);
                });
    }

    /** Cria um código novo. O callback recebe o código, ou null se não foi possível (sem rede). */
    public void criarCodigo(String nomePaciente, Resposta<String> resposta) {
        garantirConta(uid -> {
            if (uid == null) {
                resposta.receber(null);
                return;
            }
            String codigo = gerarCodigo();
            Map<String, Object> dadosPaciente = new HashMap<>();
            dadosPaciente.put(CaminhosFirestore.NOME, nomePaciente);

            Map<String, Object> dadosCodigo = new HashMap<>();
            dadosCodigo.put(CaminhosFirestore.PACIENTE_ID, uid);
            dadosCodigo.put(CaminhosFirestore.NOME_PACIENTE, nomePaciente);
            dadosCodigo.put(CaminhosFirestore.ESTADO_CODIGO, CaminhosFirestore.CODIGO_ABERTO);
            // Timestamp (e não um número) para as regras de segurança o compararem com a hora atual
            dadosCodigo.put(CaminhosFirestore.EXPIRA_EM,
                    new Timestamp(new Date(System.currentTimeMillis() + VALIDADE_CODIGO_MS)));

            WriteBatch escrita = CaminhosFirestore.bd().batch();
            escrita.set(CaminhosFirestore.paciente(uid), dadosPaciente, SetOptions.merge());
            escrita.set(CaminhosFirestore.codigo(codigo), dadosCodigo);
            escrita.commit()
                    .addOnSuccessListener(v -> resposta.receber(codigo))
                    .addOnFailureListener(e -> {
                        Log.w(TAG, "Código não criado", e);
                        resposta.receber(null);
                    });
        });
    }

    static String gerarCodigo() {
        return String.format(java.util.Locale.ROOT, "%06d", ALEATORIO.nextInt(1_000_000));
    }

    /** Avisa quando um cuidador escreve o código. */
    public ListenerRegistration ouvirPedidos(String codigo, Resposta<Pedido> aoPedir) {
        return CaminhosFirestore.codigo(codigo).addSnapshotListener((documento, erro) -> {
            if (documento == null || !documento.exists()) {
                return;
            }
            if (CaminhosFirestore.CODIGO_PEDIDO.equals(documento.getString(CaminhosFirestore.ESTADO_CODIGO))) {
                aoPedir.receber(new Pedido(codigo,
                        documento.getString(CaminhosFirestore.CUIDADOR_UID),
                        documento.getString(CaminhosFirestore.CUIDADOR_NOME)));
            }
        });
    }

    /** Aceita o cuidador e envia-lhe os lembretes e o histórico recente. */
    public void aceitar(Pedido pedido, Resposta<Boolean> resposta) {
        String uid = CaminhosFirestore.uid();
        if (uid == null || pedido.uidCuidador == null) {
            resposta.receber(false);
            return;
        }
        Map<String, Object> ligacao = new HashMap<>();
        ligacao.put(CaminhosFirestore.CUIDADORES, FieldValue.arrayUnion(pedido.uidCuidador));
        // Com update(), um ponto no nome do campo indica um campo dentro do mapa
        ligacao.put(CaminhosFirestore.NOMES_CUIDADORES + "." + pedido.uidCuidador, pedido.nomeCuidador);

        WriteBatch escrita = CaminhosFirestore.bd().batch();
        escrita.update(CaminhosFirestore.paciente(uid), ligacao);
        escrita.update(CaminhosFirestore.codigo(pedido.codigo),
                Collections.singletonMap(CaminhosFirestore.ESTADO_CODIGO, CaminhosFirestore.CODIGO_ACEITE));
        escrita.commit()
                .addOnSuccessListener(v -> {
                    Papel.definirPacienteLigado(context, true);
                    BaseDados.EXECUTOR.execute(() -> SincronizacaoPaciente.enviarTudo(context));
                    Trabalhos.agendar(context);
                    resposta.receber(true);
                })
                .addOnFailureListener(e -> {
                    Log.w(TAG, "Cuidador não aceite", e);
                    resposta.receber(false);
                });
    }

    public void recusar(Pedido pedido) {
        CaminhosFirestore.codigo(pedido.codigo)
                .update(CaminhosFirestore.ESTADO_CODIGO, CaminhosFirestore.CODIGO_RECUSADO);
    }

    /** O código só serve uma vez: apaga-se ao sair do ecrã. */
    public void apagarCodigo(String codigo) {
        CaminhosFirestore.codigo(codigo).delete();
    }

    /**
     * Cuidadores ligados, sempre atualizados (também quando um cuidador deixa de acompanhar).
     * Devolve null se o paciente nunca entrou no Firebase (logo não tem cuidadores).
     */
    public ListenerRegistration ouvirCuidadores(Resposta<List<Cuidador>> resposta) {
        String uid = CaminhosFirestore.uid();
        if (uid == null) {
            return null;
        }
        return CaminhosFirestore.paciente(uid).addSnapshotListener((documento, erro) -> {
            if (documento == null) {
                return;
            }
            List<Cuidador> lista = lerCuidadores(documento);
            Papel.definirPacienteLigado(context, !lista.isEmpty());
            resposta.receber(lista);
        });
    }

    @SuppressWarnings("unchecked")
    private static List<Cuidador> lerCuidadores(DocumentSnapshot documento) {
        List<Cuidador> lista = new ArrayList<>();
        Object uids = documento.get(CaminhosFirestore.CUIDADORES);
        Object nomes = documento.get(CaminhosFirestore.NOMES_CUIDADORES);
        Map<String, Object> mapaNomes = nomes instanceof Map ? (Map<String, Object>) nomes : new HashMap<>();
        if (uids instanceof List) {
            for (Object uid : (List<Object>) uids) {
                Object nome = mapaNomes.get(String.valueOf(uid));
                lista.add(new Cuidador(String.valueOf(uid), nome instanceof String ? (String) nome : ""));
            }
        }
        return lista;
    }

    public void removerCuidador(Cuidador cuidador) {
        String uid = CaminhosFirestore.uid();
        if (uid == null) {
            return;
        }
        Map<String, Object> alteracao = new HashMap<>();
        alteracao.put(CaminhosFirestore.CUIDADORES, FieldValue.arrayRemove(cuidador.uid));
        alteracao.put(CaminhosFirestore.NOMES_CUIDADORES + "." + cuidador.uid, FieldValue.delete());
        CaminhosFirestore.paciente(uid).update(alteracao);
    }

    /** Ao apagar todos os dados: desliga todos os cuidadores e sai da conta anónima. */
    public static void desligarTudo(Context context) {
        String uid = CaminhosFirestore.uid();
        Trabalhos.cancelar(context);
        boolean ligado = Papel.pacienteLigado(context);
        Papel.definirPacienteLigado(context, false);
        if (uid == null) {
            return;
        }
        if (!ligado) {
            FirebaseAuth.getInstance().signOut();
            return;
        }
        Map<String, Object> alteracao = new HashMap<>();
        alteracao.put(CaminhosFirestore.CUIDADORES, new ArrayList<String>());
        alteracao.put(CaminhosFirestore.NOMES_CUIDADORES, new HashMap<String, String>());
        // Só sai da conta depois de a alteração chegar ao servidor (ou falhar), senão perdia-se
        CaminhosFirestore.paciente(uid).update(alteracao)
                .addOnCompleteListener(tarefa -> FirebaseAuth.getInstance().signOut());
    }
}
