package pt.ubi.pdm.maoamiga.data.repository;

import android.content.Context;
import android.content.SharedPreferences;

import pt.ubi.pdm.maoamiga.dominio.SegurancaPin;

/**
 * Perfil local do paciente: nome, PIN (guardado como hash) e se usa a impressão digital.
 * Fica só no telemóvel (SharedPreferences privadas da app); não há conta na internet.
 */
public class PerfilRepository {

    public static final int MAX_TENTATIVAS = 5;
    public static final long BLOQUEIO_MS = 30_000;

    private static final String FICHEIRO = "perfil";
    private static final String CHAVE_NOME = "nome";
    private static final String CHAVE_SALT = "pin_salt";
    private static final String CHAVE_HASH = "pin_hash";
    private static final String CHAVE_BIOMETRIA = "biometria";
    private static final String CHAVE_TENTATIVAS = "tentativas_falhadas";
    private static final String CHAVE_BLOQUEADO_ATE = "bloqueado_ate";

    /** Resultado de uma tentativa de entrar com o PIN. */
    public static class ResultadoPin {
        public final boolean correto;
        /** Tentativas que ainda restam antes do bloqueio (só faz sentido se errado). */
        public final int tentativasRestantes;
        /** Segundos de espera, se estiver bloqueado; 0 caso contrário. */
        public final long segundosBloqueado;

        ResultadoPin(boolean correto, int tentativasRestantes, long segundosBloqueado) {
            this.correto = correto;
            this.tentativasRestantes = tentativasRestantes;
            this.segundosBloqueado = segundosBloqueado;
        }
    }

    private final SharedPreferences preferencias;

    public PerfilRepository(Context context) {
        preferencias = context.getApplicationContext()
                .getSharedPreferences(FICHEIRO, Context.MODE_PRIVATE);
    }

    public boolean existe() {
        return preferencias.contains(CHAVE_HASH);
    }

    public String getNome() {
        return preferencias.getString(CHAVE_NOME, "");
    }

    public boolean isBiometriaAtiva() {
        return preferencias.getBoolean(CHAVE_BIOMETRIA, false);
    }

    public void criar(String nome, String pin, boolean biometria) {
        String salt = SegurancaPin.gerarSalt();
        preferencias.edit()
                .putString(CHAVE_NOME, nome.trim())
                .putString(CHAVE_SALT, salt)
                .putString(CHAVE_HASH, SegurancaPin.calcularHash(pin, salt))
                .putBoolean(CHAVE_BIOMETRIA, biometria)
                .putInt(CHAVE_TENTATIVAS, 0)
                .putLong(CHAVE_BLOQUEADO_ATE, 0)
                .apply();
    }

    public void alterarNome(String nome) {
        preferencias.edit().putString(CHAVE_NOME, nome.trim()).apply();
    }

    public void alterarPin(String pin) {
        String salt = SegurancaPin.gerarSalt();
        preferencias.edit()
                .putString(CHAVE_SALT, salt)
                .putString(CHAVE_HASH, SegurancaPin.calcularHash(pin, salt))
                .putInt(CHAVE_TENTATIVAS, 0)
                .putLong(CHAVE_BLOQUEADO_ATE, 0)
                .apply();
    }

    public void definirBiometria(boolean ativa) {
        preferencias.edit().putBoolean(CHAVE_BIOMETRIA, ativa).apply();
    }

    /**
     * Verifica o PIN. Depois de MAX_TENTATIVAS erros seguidos, bloqueia durante BLOQUEIO_MS,
     * para dificultar adivinhar o PIN por tentativa e erro.
     * O cálculo do hash é lento de propósito: chamar fora da thread principal.
     */
    public ResultadoPin verificarPin(String pin, long agora) {
        long bloqueadoAte = preferencias.getLong(CHAVE_BLOQUEADO_ATE, 0);
        if (agora < bloqueadoAte) {
            return new ResultadoPin(false, 0, segundosAte(bloqueadoAte, agora));
        }
        boolean correto = SegurancaPin.verificar(pin,
                preferencias.getString(CHAVE_SALT, null),
                preferencias.getString(CHAVE_HASH, null));
        if (correto) {
            registarSucesso();
            return new ResultadoPin(true, MAX_TENTATIVAS, 0);
        }
        int falhadas = preferencias.getInt(CHAVE_TENTATIVAS, 0) + 1;
        if (falhadas >= MAX_TENTATIVAS) {
            long ate = agora + BLOQUEIO_MS;
            preferencias.edit().putInt(CHAVE_TENTATIVAS, 0).putLong(CHAVE_BLOQUEADO_ATE, ate).apply();
            return new ResultadoPin(false, 0, segundosAte(ate, agora));
        }
        preferencias.edit().putInt(CHAVE_TENTATIVAS, falhadas).apply();
        return new ResultadoPin(false, MAX_TENTATIVAS - falhadas, 0);
    }

    /** A impressão digital também conta como entrada bem-sucedida. */
    public void registarSucesso() {
        preferencias.edit().putInt(CHAVE_TENTATIVAS, 0).putLong(CHAVE_BLOQUEADO_ATE, 0).apply();
    }

    /** Apaga o perfil (usado em "Apagar todos os dados"). */
    public void apagar() {
        preferencias.edit().clear().apply();
    }

    private static long segundosAte(long instante, long agora) {
        return Math.max(1, (instante - agora + 999) / 1000);
    }
}
