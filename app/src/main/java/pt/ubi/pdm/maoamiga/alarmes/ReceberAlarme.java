package pt.ubi.pdm.maoamiga.alarmes;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

import pt.ubi.pdm.maoamiga.data.BaseDados;
import pt.ubi.pdm.maoamiga.data.entity.Lembrete;
import pt.ubi.pdm.maoamiga.remoto.Papel;

/**
 * Recebe o alarme do AlarmManager: mostra o aviso e agenda a repetição seguinte
 * (e, com cuidador ligado, a verificação de resposta).
 */
public class ReceberAlarme extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        long id = intent.getLongExtra(GestorAlarmes.EXTRA_LEMBRETE_ID, -1);
        if (id < 0) {
            return;
        }
        boolean adiado = intent.getBooleanExtra(GestorAlarmes.EXTRA_ADIADO, false);
        long previstoExtra = intent.getLongExtra(GestorAlarmes.EXTRA_PREVISTO, 0);
        long previsto = previstoExtra > 0 ? previstoExtra : System.currentTimeMillis();

        Context app = context.getApplicationContext();
        // A base de dados não pode ser lida aqui (thread principal): goAsync dá tempo para o fazer
        PendingResult resultado = goAsync();
        BaseDados.EXECUTOR.execute(() -> {
            try {
                Lembrete lembrete = BaseDados.obter(app).lembreteDao().obterPorIdSync(id);
                if (lembrete == null || !lembrete.ativo) {
                    return;
                }
                Notificacoes.mostrar(app, lembrete, previsto);
                if (!adiado && Papel.pacienteLigado(app)) {
                    GestorAlarmes.agendarVerificacao(app, lembrete, previsto);
                }
                // Um alarme adiado não mexe na série; um alarme normal agenda a repetição seguinte
                if (!adiado && lembrete.repeticao != Lembrete.REPETE_NUNCA) {
                    GestorAlarmes.agendarProxima(app, lembrete);
                }
            } finally {
                resultado.finish();
            }
        });
    }
}
