package pt.ubi.pdm.maoamiga.alarmes;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

import pt.ubi.pdm.maoamiga.data.BaseDados;

/**
 * Quando o telemóvel reinicia ou a aplicaçao é atualizada o Android apaga os alarmes e o geofence,
 * por isso voltamos a agendá-los a partir da base de dados.
 */
public class ReceberArranque extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        String acao = intent.getAction();
        if (!Intent.ACTION_BOOT_COMPLETED.equals(acao)
                && !Intent.ACTION_MY_PACKAGE_REPLACED.equals(acao)) {
            return;
        }
        Context app = context.getApplicationContext();
        PendingResult resultado = goAsync();
        BaseDados.EXECUTOR.execute(() -> {
            try {
                Agendador.reagendarTodos(app);
            } finally {
                resultado.finish();
            }
        });
    }
}
