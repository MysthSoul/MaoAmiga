package pt.ubi.pdm.maoamiga.util;

/**
 * Indica se a pessoa já entrou (PIN ou impressão digital) desde que a app foi aberta.
 * Fica só em memória: se o Android terminar a app, volta a pedir o PIN.
 */
public final class Sessao {

    private static volatile boolean ativa;

    private Sessao() {
    }

    public static boolean isAtiva() {
        return ativa;
    }

    public static void iniciar() {
        ativa = true;
    }

    public static void terminar() {
        ativa = false;
    }
}
