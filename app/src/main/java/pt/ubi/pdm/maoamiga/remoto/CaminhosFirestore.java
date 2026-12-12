package pt.ubi.pdm.maoamiga.remoto;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FirebaseFirestore;

/**
 * Onde fica cada coisa no Firestore. Estrutura:
 * <pre>
 * pacientes/{uid do paciente}            nome, cuidadores[], nomesCuidadores{uid: nome}
 *     lembretes/{idRemoto}               cópia dos lembretes (ver ConversorRemoto)
 *     registos/{automático}              respostas "feito" / "adiado"
 *     alertas/{automático}               lembretes sem resposta 30 min depois
 * codigos/{6 algarismos}                 pedido de ligação temporário (10 minutos)
 * </pre>
 * As regras de segurança (firestore.rules, na raiz do projeto) só deixam ler e escrever
 * os dados de um paciente ao próprio paciente e aos cuidadores que ele aceitou.
 */
public final class CaminhosFirestore {

    public static final String PACIENTES = "pacientes";
    public static final String LEMBRETES = "lembretes";
    public static final String REGISTOS = "registos";
    public static final String ALERTAS = "alertas";
    public static final String CODIGOS = "codigos";

    // Campos do documento do paciente
    public static final String NOME = "nome";
    public static final String CUIDADORES = "cuidadores";
    public static final String NOMES_CUIDADORES = "nomesCuidadores";

    // Campos do documento do código de ligação
    public static final String PACIENTE_ID = "pacienteId";
    public static final String NOME_PACIENTE = "nomePaciente";
    public static final String EXPIRA_EM = "expiraEm";
    public static final String ESTADO_CODIGO = "estado";
    public static final String CUIDADOR_UID = "cuidadorUid";
    public static final String CUIDADOR_NOME = "cuidadorNome";

    // Estados do código: aberto → pedido (o cuidador escreveu-o) → aceite ou recusado
    public static final String CODIGO_ABERTO = "aberto";
    public static final String CODIGO_PEDIDO = "pedido";
    public static final String CODIGO_ACEITE = "aceite";
    public static final String CODIGO_RECUSADO = "recusado";

    private CaminhosFirestore() {
    }

    public static FirebaseFirestore bd() {
        return FirebaseFirestore.getInstance();
    }

    /** Utilizador com sessão iniciada neste telemóvel (anónimo no paciente, com email no cuidador). */
    public static FirebaseUser utilizador() {
        return FirebaseAuth.getInstance().getCurrentUser();
    }

    public static String uid() {
        FirebaseUser utilizador = utilizador();
        return utilizador == null ? null : utilizador.getUid();
    }

    public static DocumentReference paciente(String pacienteId) {
        return bd().collection(PACIENTES).document(pacienteId);
    }

    public static CollectionReference lembretes(String pacienteId) {
        return paciente(pacienteId).collection(LEMBRETES);
    }

    public static CollectionReference registos(String pacienteId) {
        return paciente(pacienteId).collection(REGISTOS);
    }

    public static CollectionReference alertas(String pacienteId) {
        return paciente(pacienteId).collection(ALERTAS);
    }

    public static DocumentReference codigo(String codigo) {
        return bd().collection(CODIGOS).document(codigo);
    }
}
