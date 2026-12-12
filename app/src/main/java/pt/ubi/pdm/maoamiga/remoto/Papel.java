package pt.ubi.pdm.maoamiga.remoto;

import android.content.Context;
import android.content.SharedPreferences;

import pt.ubi.pdm.maoamiga.data.repository.PerfilRepository;

/** Guarda se a app está a ser usada por um paciente ou por um cuidador, e se o paciente tem cuidadores. */
public final class Papel {

    public enum Tipo { NENHUM, PACIENTE, CUIDADOR }

    private static final String FICHEIRO = "papel";
    private static final String CHAVE_CUIDADOR = "cuidador";
    private static final String CHAVE_LIGADO = "paciente_ligado";
    private static final String CHAVE_ULTIMO_ALERTA = "ultimo_alerta_notificado";

    private Papel() {
    }

    public static Tipo obter(Context context) {
        if (new PerfilRepository(context).existe()) {
            return Tipo.PACIENTE;
        }
        return preferencias(context).getBoolean(CHAVE_CUIDADOR, false) ? Tipo.CUIDADOR : Tipo.NENHUM;
    }

    public static void definirCuidador(Context context, boolean cuidador) {
        preferencias(context).edit().putBoolean(CHAVE_CUIDADOR, cuidador).apply();
    }

    /** Paciente: tem pelo menos um cuidador? Só nesse caso os dados são enviados. */
    public static boolean pacienteLigado(Context context) {
        return preferencias(context).getBoolean(CHAVE_LIGADO, false);
    }

    public static void definirPacienteLigado(Context context, boolean ligado) {
        preferencias(context).edit().putBoolean(CHAVE_LIGADO, ligado).apply();
    }

    /** Cuidador: hora do último alerta já notificado, para não o repetir. */
    public static long ultimoAlertaNotificado(Context context) {
        return preferencias(context).getLong(CHAVE_ULTIMO_ALERTA, 0);
    }

    public static void definirUltimoAlertaNotificado(Context context, long instante) {
        preferencias(context).edit().putLong(CHAVE_ULTIMO_ALERTA, instante).apply();
    }

    public static void limpar(Context context) {
        preferencias(context).edit().clear().apply();
    }

    private static SharedPreferences preferencias(Context context) {
        return context.getApplicationContext().getSharedPreferences(FICHEIRO, Context.MODE_PRIVATE);
    }
}
