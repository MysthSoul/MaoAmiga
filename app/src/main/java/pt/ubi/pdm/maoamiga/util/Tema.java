package pt.ubi.pdm.maoamiga.util;

import android.content.Context;

import androidx.annotation.StringRes;
import androidx.appcompat.app.AppCompatDelegate;

import pt.ubi.pdm.maoamiga.R;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

/**
 * Aparência da app: igual ao sistema (por omissão), sempre clara ou sempre escura.
 * A escolha fica guardada e é aplicada no arranque (MaoAmigaApp); o AppCompat recria os ecrãs
 * abertos quando muda, por isso não é preciso reiniciar a app.
 */
public final class Tema {

    public static final int SISTEMA = 0;
    public static final int CLARO = 1;
    public static final int ESCURO = 2;

    private static final String FICHEIRO = "aparencia";
    private static final String CHAVE = "tema";

    private Tema() {
    }

    public static int obter(Context context) {
        return context.getApplicationContext().getSharedPreferences(FICHEIRO, Context.MODE_PRIVATE)
                .getInt(CHAVE, SISTEMA);
    }

    public static void aplicar(Context context) {
        AppCompatDelegate.setDefaultNightMode(modoNoite(obter(context)));
    }

    @StringRes
    public static int nome(int tema) {
        switch (tema) {
            case CLARO:
                return R.string.tema_claro;
            case ESCURO:
                return R.string.tema_escuro;
            default:
                return R.string.tema_sistema;
        }
    }

    /** Mostra as três opções; ao escolher, guarda e aplica logo. */
    public static void escolher(Context context) {
        String[] opcoes = {
                context.getString(R.string.tema_sistema),
                context.getString(R.string.tema_claro),
                context.getString(R.string.tema_escuro)};
        new MaterialAlertDialogBuilder(context)
                .setTitle(R.string.aparencia)
                .setSingleChoiceItems(opcoes, obter(context), (dialogo, escolhido) -> {
                    context.getApplicationContext().getSharedPreferences(FICHEIRO, Context.MODE_PRIVATE)
                            .edit().putInt(CHAVE, escolhido).apply();
                    dialogo.dismiss();
                    aplicar(context);
                })
                .setNegativeButton(R.string.cancelar, null)
                .show();
    }

    private static int modoNoite(int tema) {
        switch (tema) {
            case CLARO:
                return AppCompatDelegate.MODE_NIGHT_NO;
            case ESCURO:
                return AppCompatDelegate.MODE_NIGHT_YES;
            default:
                return AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM;
        }
    }
}
