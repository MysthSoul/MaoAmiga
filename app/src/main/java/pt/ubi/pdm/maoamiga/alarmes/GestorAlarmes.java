package pt.ubi.pdm.maoamiga.alarmes;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

import pt.ubi.pdm.maoamiga.data.entity.Lembrete;
import pt.ubi.pdm.maoamiga.dominio.CalculadoraOcorrencias;
import pt.ubi.pdm.maoamiga.ui.PrincipalActivity;

/**
 * Agenda e cancela os alarmes dos lembretes por hora no AlarmManager.
 * <p>
 * Os lembretes em modo "Alarme com som" usam setAlarmClock(): o Android trata-os como o
 * despertador do telemóvel (ícone do relógio, toca em modo de poupança de energia e aparece
 * como "próximo alarme"). Os de "Notificação" usam um alarme exato normal.
 * <p>
 * Cada lembrete tem dois PendingIntent possíveis, o normal e o adiado, para que
 * "Adiar" não apague a repetição seguinte.
 */
public final class GestorAlarmes {

    public static final String EXTRA_LEMBRETE_ID = "pt.ubi.pdm.maoamiga.EXTRA_LEMBRETE_ID";
    public static final String EXTRA_ADIADO = "pt.ubi.pdm.maoamiga.EXTRA_ADIADO";
    public static final String EXTRA_PREVISTO = "pt.ubi.pdm.maoamiga.EXTRA_PREVISTO";

    public static final int MINUTOS_ADIAR = 10;
    /** Tempo sem resposta até o cuidador ser avisado. */
    public static final int MINUTOS_ATE_ALERTA = 30;

    private GestorAlarmes() {
    }

    /** Agenda a próxima ocorrência do lembrete (substitui a que já estiver agendada). */
    public static void agendarProxima(Context context, Lembrete lembrete) {
        long proxima = CalculadoraOcorrencias.proxima(lembrete, System.currentTimeMillis());
        if (proxima > 0) {
            agendarEm(context, lembrete, proxima, proxima, false);
        }
    }

    /**
     * Volta a avisar daqui a MINUTOS_ADIAR minutos. A ocorrência continua a ser a mesma
     * ("previsto"), para que o "Já tomei" seguinte conte para a hora certa.
     */
    public static void adiar(Context context, Lembrete lembrete, long previsto) {
        long quando = System.currentTimeMillis() + MINUTOS_ADIAR * 60_000L;
        agendarEm(context, lembrete, quando, previsto, true);
    }

    /** Cancela o alarme normal e o adiado. */
    public static void cancelar(Context context, long lembreteId) {
        AlarmManager alarmManager = context.getSystemService(AlarmManager.class);
        alarmManager.cancel(criarPendingIntent(context, lembreteId, 0, false));
        alarmManager.cancel(criarPendingIntent(context, lembreteId, 0, true));
    }

    /**
     * Com cuidador ligado: daqui a MINUTOS_ATE_ALERTA minutos verifica se a ocorrência teve
     * resposta; se não teve, o cuidador é avisado. Não precisa de ser exato (alarme normal).
     */
    public static void agendarVerificacao(Context context, Lembrete lembrete, long previsto) {
        Intent intent = new Intent(context, ReceberVerificacao.class)
                .putExtra(EXTRA_LEMBRETE_ID, lembrete.id)
                .putExtra(EXTRA_PREVISTO, previsto);
        PendingIntent pendingIntent = PendingIntent.getBroadcast(context, (int) lembrete.id, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        long quando = previsto + MINUTOS_ATE_ALERTA * 60_000L;
        context.getSystemService(AlarmManager.class)
                .setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, quando, pendingIntent);
    }

    public static boolean podeAgendarExatos(Context context) {
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.S
                || context.getSystemService(AlarmManager.class).canScheduleExactAlarms();
    }

    private static void agendarEm(Context context, Lembrete lembrete, long quando, long previsto,
                                  boolean adiado) {
        AlarmManager alarmManager = context.getSystemService(AlarmManager.class);
        PendingIntent pendingIntent = criarPendingIntent(context, lembrete.id, previsto, adiado);

        if (!podeAgendarExatos(context)) {
            // Sem autorização de alarmes exatos (Android 12): toca, mas pode atrasar alguns minutos
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, quando, pendingIntent);
        } else if (lembrete.modoAlerta == Lembrete.ALERTA_ALARME) {
            AlarmManager.AlarmClockInfo info =
                    new AlarmManager.AlarmClockInfo(quando, criarIntentAbrirApp(context, lembrete.id));
            alarmManager.setAlarmClock(info, pendingIntent);
        } else {
            alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, quando, pendingIntent);
        }
    }

    /** O que abre quando a pessoa toca no "próximo alarme" no ecrã de bloqueio. */
    private static PendingIntent criarIntentAbrirApp(Context context, long lembreteId) {
        Intent abrir = new Intent(context, PrincipalActivity.class)
                .setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        return PendingIntent.getActivity(context, (int) lembreteId, abrir,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    private static PendingIntent criarPendingIntent(Context context, long lembreteId, long previsto,
                                                    boolean adiado) {
        Intent intent = new Intent(context, ReceberAlarme.class)
                .putExtra(EXTRA_LEMBRETE_ID, lembreteId)
                .putExtra(EXTRA_PREVISTO, previsto)
                .putExtra(EXTRA_ADIADO, adiado);
        // requestCode diferente para o alarme normal e o adiado de cada lembrete
        int requestCode = (int) (lembreteId * 2 + (adiado ? 1 : 0));
        return PendingIntent.getBroadcast(context, requestCode, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }
}
