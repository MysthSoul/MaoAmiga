package pt.ubi.pdm.maoamiga.alarmes;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

import pt.ubi.pdm.maoamiga.data.BaseDados;
import pt.ubi.pdm.maoamiga.data.entity.Lembrete;
import pt.ubi.pdm.maoamiga.remoto.SincronizacaoPaciente;

/**
 * MINUTOS_ATE_ALERTA depois da hora de um lembrete: se a pessoa ainda não respondeu "feito",
 * envia um alerta aos cuidadores. Um "Adiar" não conta como resposta.
 */
public class ReceberVerificacao extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        long id = intent.getLongExtra(GestorAlarmes.EXTRA_LEMBRETE_ID, -1);
        long previsto = intent.getLongExtra(GestorAlarmes.EXTRA_PREVISTO, 0);
        if (id < 0 || previsto == 0) {
            return;
        }
        Context app = context.getApplicationContext();
        PendingResult resultado = goAsync();
        BaseDados.EXECUTOR.execute(() -> {
            try {
                BaseDados db = BaseDados.obter(app);
                Lembrete lembrete = db.lembreteDao().obterPorIdSync(id);
                if (lembrete != null && db.registoDao().contarFeitosSync(id, previsto) == 0) {
                    SincronizacaoPaciente.enviarAlerta(app, lembrete, previsto);
                }
            } finally {
                resultado.finish();
            }
        });
    }
}
