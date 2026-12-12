package pt.ubi.pdm.maoamiga.localizacao;

import android.annotation.SuppressLint;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.os.Build;
import android.os.IBinder;
import android.os.Looper;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;
import androidx.core.app.ServiceCompat;
import androidx.core.content.ContextCompat;

import com.google.android.gms.location.LocationCallback;
import com.google.android.gms.location.LocationRequest;
import com.google.android.gms.location.LocationResult;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.LocationSettingsRequest;
import com.google.android.gms.location.Priority;

import pt.ubi.pdm.maoamiga.R;
import pt.ubi.pdm.maoamiga.alarmes.Notificacoes;
import pt.ubi.pdm.maoamiga.ui.entrada.EntrarActivity;

/**
 * Serviço em primeiro plano que fica a pedir a localização enquanto houver lembretes por local.
 * Sem isto, com a app fechada o Android quase não atualiza a localização e as geofences só
 * disparavam quando outra app (por exemplo o Google Maps) estava aberta.
 * A posição não é usada nem enviada para lado nenhum: quem deteta a entrada/saída é o geofencing.
 */
public class ServicoLocalizacao extends Service {

    private static final String TAG = "ServicoLocalizacao";
    /** Id alto para não chocar com os ids das notificações dos lembretes. */
    private static final int ID_NOTIFICACAO = Integer.MAX_VALUE - 1;
    private static final long INTERVALO_MS = 60_000L;

    private final LocationCallback ouvinte = new LocationCallback() {
        @Override
        public void onLocationResult(@NonNull LocationResult resultado) {
            // Não fazemos nada com a posição, só precisamos que o pedido exista
        }
    };
    private boolean aPedir;

    /** Arranca o serviço. Pode ser chamado várias vezes sem problema. */
    public static void iniciar(Context context) {
        if (!PermissoesLocalizacao.temTodas(context)) {
            Log.i(TAG, "Sem autorização de localização: o serviço não arranca");
            return;
        }
        try {
            ContextCompat.startForegroundService(context, new Intent(context, ServicoLocalizacao.class));
        } catch (IllegalStateException | SecurityException e) {
            // A partir do Android 12 não dá para arrancar com a app em segundo plano.
            // Nesse caso arranca da próxima vez que a app for aberta (Agendador.verificarAoAbrir).
            Log.w(TAG, "Não foi possível arrancar o serviço agora", e);
        }
    }

    public static void parar(Context context) {
        context.stopService(new Intent(context, ServicoLocalizacao.class));
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        try {
            ServiceCompat.startForeground(this, ID_NOTIFICACAO, criarNotificacao(),
                    Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q ? ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION : 0);
        } catch (RuntimeException e) {
            Log.w(TAG, "O sistema não deixou o serviço ficar em primeiro plano", e);
            stopSelf();
            return START_NOT_STICKY;
        }
        if (!PermissoesLocalizacao.temTodas(this)) {
            stopSelf();
            return START_NOT_STICKY;
        }
        if (!aPedir) {
            pedirLocalizacao();
        }
        return START_STICKY;
    }

    @SuppressLint("MissingPermission") // verificada em PermissoesLocalizacao.temTodas()
    private void pedirLocalizacao() {
        LocationRequest pedido = new LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, INTERVALO_MS)
                .setMinUpdateIntervalMillis(INTERVALO_MS / 2)
                .build();
        // Só para diagnóstico: avisa no Logcat se a localização do telemóvel estiver desligada
        LocationServices.getSettingsClient(this)
                .checkLocationSettings(new LocationSettingsRequest.Builder().addLocationRequest(pedido).build())
                .addOnSuccessListener(r -> Log.i(TAG, "Definições de localização do telemóvel: OK"))
                .addOnFailureListener(e -> Log.w(TAG, "A localização do telemóvel está desligada ou sem precisão;"
                        + " os avisos por local não funcionam assim", e));
        try {
            LocationServices.getFusedLocationProviderClient(this)
                    .requestLocationUpdates(pedido, ouvinte, Looper.getMainLooper())
                    .addOnSuccessListener(r -> Log.i(TAG, "Serviço ativo: localização de " + INTERVALO_MS / 1000 + " em "
                            + INTERVALO_MS / 1000 + " s"))
                    .addOnFailureListener(e -> Log.w(TAG, "Falha ao pedir a localização", e));
            aPedir = true;
        } catch (SecurityException e) {
            Log.w(TAG, "Autorização de localização retirada", e);
            stopSelf();
        }
    }

    private android.app.Notification criarNotificacao() {
        PendingIntent abrir = PendingIntent.getActivity(this, 0,
                new Intent(this, EntrarActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        return new NotificationCompat.Builder(this, Notificacoes.CANAL_LOCALIZACAO)
                .setSmallIcon(R.drawable.ic_notificacao)
                .setContentTitle(getString(R.string.servico_localizacao_titulo))
                .setContentText(getString(R.string.servico_localizacao_texto))
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .setCategory(NotificationCompat.CATEGORY_SERVICE)
                .setOngoing(true)
                .setSilent(true)
                .setShowWhen(false)
                .setContentIntent(abrir)
                .build();
    }

    @Override
    public void onDestroy() {
        if (aPedir) {
            LocationServices.getFusedLocationProviderClient(this).removeLocationUpdates(ouvinte);
            aPedir = false;
            Log.i(TAG, "Serviço parado");
        }
        super.onDestroy();
    }

    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
