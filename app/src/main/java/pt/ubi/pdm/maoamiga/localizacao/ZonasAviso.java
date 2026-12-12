package pt.ubi.pdm.maoamiga.localizacao;

import android.annotation.SuppressLint;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.util.Log;

import pt.ubi.pdm.maoamiga.data.entity.Lembrete;
import pt.ubi.pdm.maoamiga.data.entity.Lugar;

import com.google.android.gms.location.Geofence;
import com.google.android.gms.location.GeofencingRequest;
import com.google.android.gms.location.LocationServices;

import java.util.Collections;

/**
 * Regista e remove as zonas de aviso (geofences) dos lembretes por local.
 * A deteção de chegada/saída é feita pelo próprio telemóvel, sem precisar de internet.
 * O id de cada geofence é o id do lembrete.
 */
public final class ZonasAviso {

    private static final String TAG = "ZonasAviso";
    /** O sistema pode juntar avisos para poupar bateria; até 1 minuto de atraso é aceitável. */
    private static final int RESPOSTA_MS = 60_000;

    private ZonasAviso() {
    }

    @SuppressLint("MissingPermission") // verificada em PermissoesLocalizacao.temTodas()
    public static void registar(Context context, Lembrete lembrete, Lugar lugar) {
        if (!PermissoesLocalizacao.temTodas(context)) {
            Log.i(TAG, "Sem autorização de localização: o lembrete " + lembrete.id + " fica sem aviso por local");
            return;
        }
        int transicao = lembrete.eventoLocal == Lembrete.EVENTO_SAIR
                ? Geofence.GEOFENCE_TRANSITION_EXIT
                : Geofence.GEOFENCE_TRANSITION_ENTER;
        Geofence geofence = new Geofence.Builder()
                .setRequestId(String.valueOf(lembrete.id))
                .setCircularRegion(lugar.latitude, lugar.longitude, lugar.raioMetros)
                .setExpirationDuration(Geofence.NEVER_EXPIRE)
                .setTransitionTypes(transicao)
                .setNotificationResponsiveness(RESPOSTA_MS)
                .build();
        // Sem aviso inicial: quem cria o lembrete dentro da farmácia não quer ser avisado logo
        GeofencingRequest pedido = new GeofencingRequest.Builder()
                .setInitialTrigger(0)
                .addGeofence(geofence)
                .build();
        try {
            LocationServices.getGeofencingClient(context)
                    .addGeofences(pedido, criarPendingIntent(context))
                    .addOnFailureListener(erro -> Log.w(TAG, "Falha ao registar a geofence " + lembrete.id, erro));
        } catch (SecurityException e) {
            Log.w(TAG, "Autorização de localização retirada", e);
        }
    }

    public static void remover(Context context, long lembreteId) {
        try {
            LocationServices.getGeofencingClient(context)
                    .removeGeofences(Collections.singletonList(String.valueOf(lembreteId)));
        } catch (RuntimeException e) {
            // Ex.: telemóvel sem Google Play Services. Não há nada para remover.
            Log.w(TAG, "Não foi possível remover a geofence " + lembreteId, e);
        }
    }

    /** Tem de ser MUTABLE: os Google Play Services acrescentam ao Intent os dados do evento. */
    private static PendingIntent criarPendingIntent(Context context) {
        Intent intent = new Intent(context, ReceberZonaAviso.class);
        return PendingIntent.getBroadcast(context, 0, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_MUTABLE);
    }
}
