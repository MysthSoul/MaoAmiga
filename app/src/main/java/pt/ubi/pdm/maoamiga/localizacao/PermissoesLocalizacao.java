package pt.ubi.pdm.maoamiga.localizacao;

import android.Manifest;
import android.content.Context;
import android.content.pm.PackageManager;

import androidx.core.content.ContextCompat;

/**
 * Verificações das autorizações de localização.
 * Os avisos por local precisam de duas: localização precisa (enquanto a app está aberta)
 * e localização em segundo plano ("Permitir sempre"), pedida à parte a partir do Android 10.
 */
public final class PermissoesLocalizacao {

    private PermissoesLocalizacao() {
    }

    public static boolean temPrecisa(Context context) {
        return concedida(context, Manifest.permission.ACCESS_FINE_LOCATION);
    }

    public static boolean temSegundoPlano(Context context) {
        return concedida(context, Manifest.permission.ACCESS_BACKGROUND_LOCATION);
    }

    public static boolean temTodas(Context context) {
        return temPrecisa(context) && temSegundoPlano(context);
    }

    private static boolean concedida(Context context, String permissao) {
        return ContextCompat.checkSelfPermission(context, permissao) == PackageManager.PERMISSION_GRANTED;
    }
}
