package pt.ubi.pdm.maoamiga.localizacao;

import android.annotation.SuppressLint;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.util.Log;

import pt.ubi.pdm.maoamiga.data.entity.Lembrete;
import pt.ubi.pdm.maoamiga.data.entity.Lugar;

import com.google.android.gms.common.api.ApiException;
import com.google.android.gms.location.Geofence;
import com.google.android.gms.location.GeofenceStatusCodes;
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
    /** Atraso máximo que o sistema pode juntar ao aviso para poupar bateria. */
    private static final int RESPOSTA_MS = 5_000;
    private static final String PREFERENCIAS = "zonas_aviso";
    private static final String CHAVE_PENDENTES = "pendentes_sem_autorizacao";

    private ZonasAviso() {
    }

    @SuppressLint("MissingPermission") // verificada em PermissoesLocalizacao.temTodas()
    public static void registar(Context context, Lembrete lembrete, Lugar lugar) {
        if (!PermissoesLocalizacao.temTodas(context)) {
            Log.i(TAG, "Sem autorização de localização: o lembrete " + lembrete.id + " fica sem aviso por local");
            // Fica marcado para ser registado quando a autorização for dada (mesmo nas Definições do telemóvel)
            preferencias(context).edit().putBoolean(CHAVE_PENDENTES, true).apply();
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
                    .addOnSuccessListener(nada -> Log.i(TAG, "Zona registada: lembrete " + lembrete.id
                            + " em " + lugar.latitude + ", " + lugar.longitude + " (raio " + lugar.raioMetros + " m, "
                            + (transicao == Geofence.GEOFENCE_TRANSITION_EXIT ? "ao sair" : "ao chegar") + ")"))
                    .addOnFailureListener(erro -> Log.w(TAG, "Falha ao registar a geofence " + lembrete.id
                            + ": " + descreverErro(erro), erro));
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

    /**
     * Liga ou desliga o serviço que mantém a localização atualizada (ServicoLocalizacao).
     * O Android só verifica as zonas de aviso quando alguma app pede a localização; com a app fechada,
     * sem este serviço, os avisos só chegavam quando outra app (ex.: Google Maps) a estava a usar.
     */
    public static void definirPedidoDeLocalizacao(Context context, boolean ativo) {
        if (ativo) {
            ServicoLocalizacao.iniciar(context);
        } else {
            ServicoLocalizacao.parar(context);
        }
    }

    /**
     * Se algum lembrete ficou sem zona por falta de autorização e ela já foi dada (por exemplo nas
     * Definições do telemóvel, fora da app), volta a registar tudo. Chamado quando a app é aberta.
     */
    public static boolean haPendentesParaRegistar(Context context) {
        if (preferencias(context).getBoolean(CHAVE_PENDENTES, false) && PermissoesLocalizacao.temTodas(context)) {
            preferencias(context).edit().remove(CHAVE_PENDENTES).apply();
            Log.i(TAG, "Autorização de localização dada: a registar as zonas que faltavam");
            return true;
        }
        return false;
    }

    private static SharedPreferences preferencias(Context context) {
        return context.getApplicationContext().getSharedPreferences(PREFERENCIAS, Context.MODE_PRIVATE);
    }

    /** Ex.: "GEOFENCE_NOT_AVAILABLE" quando a localização do telemóvel está desligada. */
    private static String descreverErro(Exception erro) {
        if (erro instanceof ApiException) {
            return GeofenceStatusCodes.getStatusCodeString(((ApiException) erro).getStatusCode());
        }
        return String.valueOf(erro.getMessage());
    }

    /** Tem de ser MUTABLE: os Google Play Services acrescentam ao Intent os dados do evento. */
    private static PendingIntent criarPendingIntent(Context context) {
        Intent intent = new Intent(context, ReceberZonaAviso.class);
        return PendingIntent.getBroadcast(context, 0, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_MUTABLE);
    }
}
