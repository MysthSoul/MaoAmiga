package pt.ubi.pdm.maoamiga.util;

import android.content.Context;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.EditText;

import androidx.annotation.StringRes;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import pt.ubi.pdm.maoamiga.R;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputLayout;

/**
 * Pequenas ajudas de interface usadas em vários ecrãs.
 */
public final class UtilInterface {

    private UtilInterface() {
    }

    /**
     * Afasta o conteúdo das barras do sistema e do teclado
     * (necessário com edge-to-edge, obrigatório a partir do Android 15).
     */
    public static void aplicarInsets(View raiz) {
        ViewCompat.setOnApplyWindowInsetsListener(raiz, (vista, insets) -> {
            Insets barras = insets.getInsets(WindowInsetsCompat.Type.systemBars()
                    | WindowInsetsCompat.Type.ime());
            vista.setPadding(barras.left, barras.top, barras.right, barras.bottom);
            return WindowInsetsCompat.CONSUMED;
        });
    }

    /**
     * Pede confirmação antes de uma ação destrutiva. A mensagem deve dizer exatamente
     * o que vai ser apagado (ex.: o nome do lembrete), em vez de um "Tem a certeza?" genérico.
     */
    public static void confirmarEliminacao(Context context, @StringRes int titulo, CharSequence mensagem,
                                           Runnable aoConfirmar) {
        confirmar(context, titulo, mensagem, R.string.eliminar, aoConfirmar);
    }

    public static void confirmar(Context context, @StringRes int titulo, CharSequence mensagem,
                                 @StringRes int textoConfirmar, Runnable aoConfirmar) {
        new MaterialAlertDialogBuilder(context)
                .setTitle(titulo)
                .setMessage(mensagem)
                .setNegativeButton(R.string.cancelar, null)
                .setPositiveButton(textoConfirmar, (dialogo, botao) -> aoConfirmar.run())
                .show();
    }

    /**
     * Mostra (ou limpa, com erro == 0) a mensagem de erro de um campo.
     * @return true se havia erro
     */
    public static boolean mostrarErro(TextInputLayout campo, @StringRes int erro) {
        campo.setError(erro == 0 ? null : campo.getContext().getString(erro));
        return erro != 0;
    }

    /** Apaga a mensagem de erro de um campo assim que a pessoa volta a escrever. */
    public static void limparErroAoEscrever(TextInputLayout campo) {
        aoEscrever(campo, () -> campo.setError(null));
    }

    /** Corre "acao" sempre que o texto do campo muda. */
    public static void aoEscrever(TextInputLayout campo, Runnable acao) {
        EditText texto = campo.getEditText();
        if (texto == null) {
            return;
        }
        texto.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                acao.run();
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });
    }

    public static String lerTexto(TextInputLayout campo) {
        EditText texto = campo.getEditText();
        return texto == null || texto.getText() == null ? "" : texto.getText().toString().trim();
    }
}
