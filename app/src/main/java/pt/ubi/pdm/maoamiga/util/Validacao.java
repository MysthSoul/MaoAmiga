package pt.ubi.pdm.maoamiga.util;

import androidx.annotation.StringRes;

import pt.ubi.pdm.maoamiga.R;
import pt.ubi.pdm.maoamiga.data.entity.Lembrete;

/**
 * Regras de validação dos formulários.
 * Cada método devolve 0 se o valor é válido, ou o id do texto de erro em strings.xml.
 * Os limites têm de coincidir com os números escritos nas mensagens de erro.
 */
public final class Validacao {

    public static final int MAX_TITULO = 60;
    public static final int MAX_DESCRICAO = 300;
    public static final int MAX_NOME_LUGAR = 40;
    public static final int MAX_NOME_PESSOA = 30;
    public static final int TAMANHO_PIN = 4;
    public static final int INTERVALO_MIN = 1;
    public static final int INTERVALO_MAX = 24;
    public static final int RAIO_MIN = 100;
    public static final int RAIO_MAX = 2000;
    /** O Firebase recusa palavras-passe com menos de 6 caracteres. */
    public static final int MIN_PALAVRA_PASSE = 6;
    public static final int TAMANHO_CODIGO_LIGACAO = 6;

    private Validacao() {
    }

    // ---------- Lembretes ----------

    @StringRes
    public static int validarTitulo(String titulo) {
        if (vazio(titulo)) {
            return R.string.erro_titulo_obrigatorio;
        }
        if (titulo.trim().length() > MAX_TITULO) {
            return R.string.erro_titulo_longo;
        }
        return 0;
    }

    @StringRes
    public static int validarDescricao(String descricao) {
        if (descricao != null && descricao.trim().length() > MAX_DESCRICAO) {
            return R.string.erro_descricao_longa;
        }
        return 0;
    }

    @StringRes
    public static int validarIntervalo(String texto) {
        if (vazio(texto)) {
            return R.string.erro_intervalo_obrigatorio;
        }
        Integer horas = lerInteiro(texto);
        if (horas == null || horas < INTERVALO_MIN || horas > INTERVALO_MAX) {
            return R.string.erro_intervalo_invalido;
        }
        return 0;
    }

    /** Um lembrete que não se repete tem de ficar marcado para o futuro. */
    @StringRes
    public static int validarDataHora(long dataHora, int repeticao, long agora) {
        if (repeticao == Lembrete.REPETE_NUNCA && dataHora <= agora) {
            return R.string.erro_data_passado;
        }
        return 0;
    }

    // ---------- Lugares ----------

    @StringRes
    public static int validarNomeLugar(String nome) {
        if (vazio(nome)) {
            return R.string.erro_nome_lugar_obrigatorio;
        }
        if (nome.trim().length() > MAX_NOME_LUGAR) {
            return R.string.erro_nome_lugar_longo;
        }
        return 0;
    }

    /** O sítio vem do mapa, da pesquisa da rua ou do GPS; só falta garantir que existe. */
    @StringRes
    public static int validarSitio(Double latitude, Double longitude) {
        if (latitude == null || longitude == null) {
            return R.string.erro_sitio_obrigatorio;
        }
        if (latitude < -90 || latitude > 90 || longitude < -180 || longitude > 180) {
            return R.string.erro_sitio_invalido;
        }
        return 0;
    }

    @StringRes
    public static int validarRaio(String texto) {
        if (vazio(texto)) {
            return R.string.erro_raio_obrigatorio;
        }
        Integer raio = lerInteiro(texto);
        if (raio == null || raio < RAIO_MIN || raio > RAIO_MAX) {
            return R.string.erro_raio_invalido;
        }
        return 0;
    }

    // ---------- Perfil ----------

    @StringRes
    public static int validarNomePessoa(String nome) {
        if (vazio(nome)) {
            return R.string.erro_nome_obrigatorio;
        }
        if (nome.trim().length() > MAX_NOME_PESSOA) {
            return R.string.erro_nome_longo;
        }
        return 0;
    }

    @StringRes
    public static int validarPin(String pin) {
        if (vazio(pin)) {
            return R.string.erro_pin_obrigatorio;
        }
        if (!pin.matches("\\d{" + TAMANHO_PIN + "}")) {
            return R.string.erro_pin_formato;
        }
        if (pinDemasiadoSimples(pin)) {
            return R.string.erro_pin_simples;
        }
        return 0;
    }

    @StringRes
    public static int validarConfirmacaoPin(String pin, String confirmacao) {
        if (vazio(confirmacao)) {
            return R.string.erro_confirmacao_obrigatoria;
        }
        if (!confirmacao.equals(pin)) {
            return R.string.erro_pins_diferentes;
        }
        return 0;
    }

    /** Rejeita PINs fáceis de adivinhar: todos iguais (1111) ou seguidos (1234, 4321). */
    static boolean pinDemasiadoSimples(String pin) {
        boolean iguais = true;
        boolean crescente = true;
        boolean decrescente = true;
        for (int i = 1; i < pin.length(); i++) {
            int diferenca = pin.charAt(i) - pin.charAt(i - 1);
            iguais &= diferenca == 0;
            crescente &= diferenca == 1;
            decrescente &= diferenca == -1;
        }
        return iguais || crescente || decrescente;
    }

    // ---------- Cuidador ----------

    /** Verificação simples (algo@algo.algo); a confirmação real é feita pelo Firebase. */
    @StringRes
    public static int validarEmail(String email) {
        if (vazio(email)) {
            return R.string.erro_email_obrigatorio;
        }
        if (!email.trim().matches("[^\\s@]+@[^\\s@]+\\.[^\\s@]+")) {
            return R.string.erro_email_invalido;
        }
        return 0;
    }

    @StringRes
    public static int validarPalavraPasse(String palavraPasse) {
        if (vazio(palavraPasse)) {
            return R.string.erro_palavra_passe_obrigatoria;
        }
        if (palavraPasse.length() < MIN_PALAVRA_PASSE) {
            return R.string.erro_palavra_passe_fraca;
        }
        return 0;
    }

    /** Aceita espaços (ex.: "482 913", como aparece no ecrã do paciente). */
    @StringRes
    public static int validarCodigoLigacao(String codigo) {
        if (vazio(codigo)) {
            return R.string.erro_codigo_obrigatorio;
        }
        if (!limparCodigo(codigo).matches("\\d{" + TAMANHO_CODIGO_LIGACAO + "}")) {
            return R.string.erro_codigo_invalido;
        }
        return 0;
    }

    public static String limparCodigo(String codigo) {
        return codigo == null ? "" : codigo.replaceAll("\\s", "");
    }

    // ---------- Auxiliares ----------

    public static Integer lerInteiro(String texto) {
        if (texto == null) {
            return null;
        }
        try {
            return Integer.parseInt(texto.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static boolean vazio(String texto) {
        return texto == null || texto.trim().isEmpty();
    }
}
