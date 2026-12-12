package pt.ubi.pdm.maoamiga.localizacao;

import android.annotation.SuppressLint;
import android.content.Context;
import android.location.Location;

import pt.ubi.pdm.maoamiga.util.Resposta;

import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.Priority;
import com.google.android.gms.tasks.CancellationTokenSource;

/**
 * Obtém a posição atual do telemóvel (GPS), para criar um lugar sem precisar de mapa nem de internet.
 */
public final class LocalizacaoAtual {

    private LocalizacaoAtual() {
    }

    /** O callback recebe a localização, ou null se não foi possível obtê-la. */
    @SuppressLint("MissingPermission") // verificada em PermissoesLocalizacao.temPrecisa()
    public static void obter(Context context, Resposta<Location> resultado) {
        if (!PermissoesLocalizacao.temPrecisa(context)) {
            resultado.receber(null);
            return;
        }
        try {
            LocationServices.getFusedLocationProviderClient(context)
                    .getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, new CancellationTokenSource().getToken())
                    .addOnSuccessListener(resultado::receber)
                    .addOnFailureListener(erro -> resultado.receber(null));
        } catch (SecurityException e) {
            resultado.receber(null);
        }
    }
}
