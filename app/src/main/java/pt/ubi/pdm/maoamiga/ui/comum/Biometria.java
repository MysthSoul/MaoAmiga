package pt.ubi.pdm.maoamiga.ui.comum;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.biometric.BiometricManager;
import androidx.biometric.BiometricPrompt;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.FragmentActivity;

import pt.ubi.pdm.maoamiga.R;

/**
 * Entrada com impressão digital (ou outro desbloqueio biométrico do telemóvel).
 * A verificação é feita pelo Android: a app nunca vê a impressão digital.
 */
public final class Biometria {

    private static final int TIPO = BiometricManager.Authenticators.BIOMETRIC_WEAK;

    private Biometria() {
    }

    /** O telemóvel tem sensor e a pessoa já registou pelo menos uma impressão digital. */
    public static boolean disponivel(Context context) {
        return BiometricManager.from(context).canAuthenticate(TIPO) == BiometricManager.BIOMETRIC_SUCCESS;
    }

    /** Mostra o pedido de impressão digital; "aoConseguir" só corre se a verificação tiver sucesso. */
    public static void autenticar(FragmentActivity atividade, Runnable aoConseguir) {
        BiometricPrompt pedido = new BiometricPrompt(atividade, ContextCompat.getMainExecutor(atividade),
                new BiometricPrompt.AuthenticationCallback() {
                    @Override
                    public void onAuthenticationSucceeded(@NonNull BiometricPrompt.AuthenticationResult resultado) {
                        aoConseguir.run();
                    }
                    // Erros e cancelamentos: a pessoa continua no ecrã e pode usar o PIN
                });
        BiometricPrompt.PromptInfo info = new BiometricPrompt.PromptInfo.Builder()
                .setTitle(atividade.getString(R.string.biometria_titulo))
                .setSubtitle(atividade.getString(R.string.biometria_subtitulo))
                .setNegativeButtonText(atividade.getString(R.string.biometria_usar_pin))
                .setAllowedAuthenticators(TIPO)
                .build();
        pedido.authenticate(info);
    }
}
