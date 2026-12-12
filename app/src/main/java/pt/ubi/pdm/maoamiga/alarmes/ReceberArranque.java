package pt.ubi.pdm.maoamiga.alarmes;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

import pt.ubi.pdm.maoamiga.data.BaseDados;

/**
 * O Android apaga alarmes e geofences quando o telemóvel reinicia ou a app é atualizada.
 * Este receiver volta a agendá-los a partir do que está guardado no Room.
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
