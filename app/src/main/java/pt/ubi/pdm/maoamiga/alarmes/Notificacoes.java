package pt.ubi.pdm.maoamiga.alarmes;

import android.Manifest;
import android.annotation.SuppressLint;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.media.AudioAttributes;
import android.media.RingtoneManager;
import android.os.Build;
import android.text.TextUtils;

import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;

import pt.ubi.pdm.maoamiga.R;
import pt.ubi.pdm.maoamiga.data.entity.Lembrete;
import pt.ubi.pdm.maoamiga.ui.cuidador.PacienteActivity;
import pt.ubi.pdm.maoamiga.util.FormatoLembrete;

/**
 * Cria os canais de notificação e mostra os avisos dos lembretes.
 */
public final class Notificacoes {

    public static final String CANAL_LEMBRETES = "canal_lembretes";
    public static final String CANAL_ALARMES = "canal_alarmes";
    public static final String CANAL_CUIDADOR = "canal_cuidador";
    /** Notificação obrigatória do serviço de localização: silenciosa e discreta. */
    public static final String CANAL_LOCALIZACAO = "canal_localizacao";

    private Notificacoes() {
    }

    /** Chamado uma vez no arranque da app (MaoAmigaApp). */
    public static void criarCanais(Context context) {
        NotificationManager gestor = context.getSystemService(NotificationManager.class);

        NotificationChannel lembretes = new NotificationChannel(CANAL_LEMBRETES,
                context.getString(R.string.canal_lembretes_nome), NotificationManager.IMPORTANCE_HIGH);
        lembretes.setDescription(context.getString(R.string.canal_lembretes_descricao));

        NotificationChannel alarmes = new NotificationChannel(CANAL_ALARMES,
                context.getString(R.string.canal_alarmes_nome), NotificationManager.IMPORTANCE_HIGH);
        alarmes.setDescription(context.getString(R.string.canal_alarmes_descricao));
        AudioAttributes atributos = new AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ALARM)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build();
        alarmes.setSound(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM), atributos);
        alarmes.enableVibration(true);

        NotificationChannel cuidador = new NotificationChannel(CANAL_CUIDADOR,
                context.getString(R.string.canal_cuidador_nome), NotificationManager.IMPORTANCE_HIGH);
        cuidador.setDescription(context.getString(R.string.canal_cuidador_descricao));

        NotificationChannel localizacao = new NotificationChannel(CANAL_LOCALIZACAO,
                context.getString(R.string.canal_localizacao_nome), NotificationManager.IMPORTANCE_LOW);
        localizacao.setDescription(context.getString(R.string.canal_localizacao_descricao));
        localizacao.setShowBadge(false);

        gestor.createNotificationChannel(lembretes);
        gestor.createNotificationChannel(alarmes);
        gestor.createNotificationChannel(cuidador);
        gestor.createNotificationChannel(localizacao);
    }

    public static boolean podeNotificar(Context context) {
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU
                || ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
                == PackageManager.PERMISSION_GRANTED;
    }

    @SuppressLint("MissingPermission") // verificada em podeNotificar()
    public static void mostrar(Context context, Lembrete lembrete, long previsto) {
        if (!podeNotificar(context)) {
            return;
        }
        boolean alarme = lembrete.modoAlerta == Lembrete.ALERTA_ALARME;

        // Tocar na notificação abre o ecrã de resposta ("Já tomei"/"Feito" e, se for por hora, "Adiar")
        PendingIntent piAbrir = PendingIntent.getActivity(context, (int) lembrete.id,
                AlarmeActivity.criarIntent(context, lembrete, previsto),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        String texto = TextUtils.isEmpty(lembrete.descricao)
                ? context.getString(R.string.notificacao_texto_padrao,
                FormatoLembrete.rotuloFeito(context, lembrete))
                : lembrete.descricao;

        NotificationCompat.Builder construtor = new NotificationCompat.Builder(context,
                alarme ? CANAL_ALARMES : CANAL_LEMBRETES)
                .setSmallIcon(R.drawable.ic_notificacao)
                .setContentTitle(lembrete.titulo)
                .setContentText(texto)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(texto))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setCategory(alarme ? NotificationCompat.CATEGORY_ALARM : NotificationCompat.CATEGORY_REMINDER)
                .setContentIntent(piAbrir)
                .setAutoCancel(true)
                .setOngoing(alarme) // um alarme só desaparece com uma resposta
                .addAction(0, FormatoLembrete.rotuloFeito(context, lembrete),
                        ReceberAcaoNotificacao.criarPendingIntent(context, lembrete.id, previsto,
                                ReceberAcaoNotificacao.ACAO_FEITO));
        // Adiar volta a avisar daqui a 10 minutos (também nos lembretes por local), quantas vezes for preciso
        construtor.addAction(0, context.getString(R.string.acao_adiar, GestorAlarmes.MINUTOS_ADIAR),
                ReceberAcaoNotificacao.criarPendingIntent(context, lembrete.id, previsto,
                        ReceberAcaoNotificacao.ACAO_ADIAR));
        if (alarme) {
            // Como o despertador: abre o mesmo ecrã por cima de tudo, mesmo bloqueado
            construtor.setFullScreenIntent(piAbrir, true);
        }

        NotificationManagerCompat.from(context).notify(idNotificacao(lembrete.id), construtor.build());
    }

    /** No telemóvel do cuidador: "A Maria não respondeu a «Tomar Brufen» (14:00)". */
    @SuppressLint("MissingPermission") // verificada em podeNotificar()
    public static void mostrarAlertaCuidador(Context context, String pacienteId, String nomePaciente,
                                             String titulo, long previsto) {
        if (!podeNotificar(context)) {
            return;
        }
        // Cada paciente tem a sua notificação; um alerta novo do mesmo paciente substitui o anterior
        int idNotificacao = pacienteId.hashCode();
        PendingIntent abrir = PendingIntent.getActivity(context, idNotificacao,
                PacienteActivity.criarIntent(context, pacienteId, nomePaciente)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        String texto = context.getString(R.string.alerta_cuidador_texto, nomePaciente, titulo,
                FormatoLembrete.formatarHora(context, previsto));
        NotificationCompat.Builder construtor = new NotificationCompat.Builder(context, CANAL_CUIDADOR)
                .setSmallIcon(R.drawable.ic_notificacao)
                .setContentTitle(context.getString(R.string.alerta_cuidador_titulo))
                .setContentText(texto)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(texto))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setCategory(NotificationCompat.CATEGORY_REMINDER)
                .setContentIntent(abrir)
                .setAutoCancel(true);
        NotificationManagerCompat.from(context).notify(idNotificacao, construtor.build());
    }

    public static void cancelar(Context context, long lembreteId) {
        NotificationManagerCompat.from(context).cancel(idNotificacao(lembreteId));
    }

    private static int idNotificacao(long lembreteId) {
        return (int) lembreteId;
    }
}
