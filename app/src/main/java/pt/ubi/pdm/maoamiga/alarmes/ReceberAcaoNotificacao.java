package pt.ubi.pdm.maoamiga.alarmes;

import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

import pt.ubi.pdm.maoamiga.data.BaseDados;
import pt.ubi.pdm.maoamiga.data.entity.Registo;
import pt.ubi.pdm.maoamiga.data.repository.RegistoRepository;

/**
 * Trata os botões "Já tomei" e "Adiar" da notificação.
 */
public class ReceberAcaoNotificacao extends BroadcastReceiver {

    public static final String ACAO_FEITO = "pt.ubi.pdm.maoamiga.ACAO_FEITO";
    public static final String ACAO_ADIAR = "pt.ubi.pdm.maoamiga.ACAO_ADIAR";

    public static PendingIntent criarPendingIntent(Context context, long lembreteId, long previsto,
                                                   String acao) {
        Intent intent = new Intent(context, ReceberAcaoNotificacao.class)
                .setAction(acao)
                .putExtra(GestorAlarmes.EXTRA_LEMBRETE_ID, lembreteId)
                .putExtra(GestorAlarmes.EXTRA_PREVISTO, previsto);
        int requestCode = (int) (lembreteId * 2 + (ACAO_FEITO.equals(acao) ? 0 : 1));
        return PendingIntent.getBroadcast(context, requestCode, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    @Override
    public void onReceive(Context context, Intent intent) {
        long id = intent.getLongExtra(GestorAlarmes.EXTRA_LEMBRETE_ID, -1);
        long previsto = intent.getLongExtra(GestorAlarmes.EXTRA_PREVISTO, System.currentTimeMillis());
        int estado;
        if (ACAO_FEITO.equals(intent.getAction())) {
            estado = Registo.ESTADO_FEITO;
        } else if (ACAO_ADIAR.equals(intent.getAction())) {
            estado = Registo.ESTADO_ADIADO;
        } else {
            return;
        }
        if (id < 0) {
            return;
        }
        Context app = context.getApplicationContext();
        PendingResult resultado = goAsync();
        BaseDados.EXECUTOR.execute(() -> {
            try {
                new RegistoRepository(app).responderSync(id, previsto, estado);
            } finally {
                resultado.finish();
            }
        });
    }
}
