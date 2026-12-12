package pt.ubi.pdm.maoamiga.remoto;

import android.content.Context;

import androidx.annotation.StringRes;

import pt.ubi.pdm.maoamiga.R;
import pt.ubi.pdm.maoamiga.util.Resposta;

import com.google.firebase.FirebaseNetworkException;
import com.google.firebase.FirebaseTooManyRequestsException;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException;
import com.google.firebase.auth.FirebaseAuthInvalidUserException;
import com.google.firebase.auth.FirebaseAuthUserCollisionException;
import com.google.firebase.auth.FirebaseAuthWeakPasswordException;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.UserProfileChangeRequest;

/**
 * Conta do cuidador no Firebase Authentication (email e palavra-passe).
 * Os callbacks recebem 0 se correu bem, ou o texto de erro (R.string) para mostrar.
 */
public class ContaCuidador {

    private final Context context;
    private final FirebaseAuth auth = FirebaseAuth.getInstance();

    public ContaCuidador(Context context) {
        this.context = context.getApplicationContext();
    }

    /** uid do cuidador com sessão iniciada, ou null (a conta anónima do paciente não conta). */
    public static String uidCuidador() {
        FirebaseUser utilizador = CaminhosFirestore.utilizador();
        return utilizador == null || utilizador.isAnonymous() ? null : utilizador.getUid();
    }

    public static String nomeCuidador() {
        FirebaseUser utilizador = CaminhosFirestore.utilizador();
        if (utilizador == null) {
            return "";
        }
        String nome = utilizador.getDisplayName();
        return nome != null && !nome.isEmpty() ? nome : String.valueOf(utilizador.getEmail());
    }

    public void entrar(String email, String palavraPasse, Resposta<Integer> resposta) {
        auth.signInWithEmailAndPassword(email, palavraPasse)
                .addOnSuccessListener(r -> concluirEntrada(resposta))
                .addOnFailureListener(e -> resposta.receber(mensagemDeErro(e)));
    }

    public void criarConta(String nome, String email, String palavraPasse, Resposta<Integer> resposta) {
        auth.createUserWithEmailAndPassword(email, palavraPasse)
                .addOnSuccessListener(r -> {
                    FirebaseUser utilizador = r.getUser();
                    if (utilizador == null) {
                        resposta.receber(R.string.erro_conta_desconhecido);
                        return;
                    }
                    // O nome é o que o paciente vê quando o cuidador pede para o acompanhar
                    utilizador.updateProfile(new UserProfileChangeRequest.Builder().setDisplayName(nome).build())
                            .addOnCompleteListener(t -> concluirEntrada(resposta));
                })
                .addOnFailureListener(e -> resposta.receber(mensagemDeErro(e)));
    }

    /** Envia um email para definir uma palavra-passe nova. */
    public void recuperarPalavraPasse(String email, Resposta<Integer> resposta) {
        auth.sendPasswordResetEmail(email)
                .addOnSuccessListener(v -> resposta.receber(0))
                .addOnFailureListener(e -> resposta.receber(mensagemDeErro(e)));
    }

    public void sair() {
        Trabalhos.cancelar(context);
        auth.signOut();
        Papel.limpar(context);
    }

    private void concluirEntrada(Resposta<Integer> resposta) {
        Papel.definirCuidador(context, true);
        // Os alertas antigos veem-se no ecrã do paciente; só os novos geram notificação
        Papel.definirUltimoAlertaNotificado(context, System.currentTimeMillis());
        Trabalhos.agendar(context);
        resposta.receber(0);
    }

    /** Traduz os erros do Firebase para mensagens claras em português. */
    @StringRes
    static int mensagemDeErro(Exception e) {
        if (e instanceof FirebaseNetworkException) {
            return R.string.erro_sem_internet;
        } else if (e instanceof FirebaseAuthWeakPasswordException) {
            return R.string.erro_palavra_passe_fraca;
        } else if (e instanceof FirebaseAuthUserCollisionException) {
            return R.string.erro_email_ja_usado;
        } else if (e instanceof FirebaseAuthInvalidUserException
                || e instanceof FirebaseAuthInvalidCredentialsException) {
            // Por segurança o Firebase não diz se o erro está no email ou na palavra-passe
            return R.string.erro_credenciais_erradas;
        } else if (e instanceof FirebaseTooManyRequestsException) {
            return R.string.erro_demasiadas_tentativas;
        }
        return R.string.erro_conta_desconhecido;
    }
}
