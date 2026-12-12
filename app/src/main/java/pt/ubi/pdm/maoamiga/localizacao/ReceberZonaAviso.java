package pt.ubi.pdm.maoamiga.localizacao;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.util.Log;

import pt.ubi.pdm.maoamiga.alarmes.Notificacoes;
import pt.ubi.pdm.maoamiga.data.BaseDados;
import pt.ubi.pdm.maoamiga.data.entity.Lembrete;

import com.google.android.gms.location.Geofence;
import com.google.android.gms.location.GeofenceStatusCodes;
import com.google.android.gms.location.GeofencingEvent;

import java.util.ArrayList;
import java.util.List;

/**
 * Recebe do sistema o aviso de que a pessoa chegou a (ou saiu de) um lugar e mostra o lembrete.
 */
public class ReceberZonaAviso extends BroadcastReceiver {

    private static final String TAG = "ReceberZonaAviso";

    @Override
    public void onReceive(Context context, Intent intent) {
        GeofencingEvent evento = GeofencingEvent.fromIntent(intent);
        if (evento == null) {
            return;
        }
        if (evento.hasError()) {
            Log.w(TAG, GeofenceStatusCodes.getStatusCodeString(evento.getErrorCode()));
            return;
        }
        List<Geofence> geofences = evento.getTriggeringGeofences();
        if (geofences == null || geofences.isEmpty()) {
            return;
        }
        List<Long> ids = new ArrayList<>();
        for (Geofence geofence : geofences) {
            try {
                ids.add(Long.parseLong(geofence.getRequestId()));
            } catch (NumberFormatException e) {
                Log.w(TAG, "Geofence com id inesperado: " + geofence.getRequestId());
            }
        }

        Context app = context.getApplicationContext();
        PendingResult resultado = goAsync();
        BaseDados.EXECUTOR.execute(() -> {
            try {
                long agora = System.currentTimeMillis();
                for (long id : ids) {
                    Lembrete lembrete = BaseDados.obter(app).lembreteDao().obterPorIdSync(id);
                    if (lembrete != null && lembrete.ativo && lembrete.porLocal()) {
                        Notificacoes.mostrar(app, lembrete, agora);
                    }
                }
            } finally {
                resultado.finish();
            }
        });
    }
}
