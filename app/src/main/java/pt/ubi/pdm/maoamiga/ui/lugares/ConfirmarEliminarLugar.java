package pt.ubi.pdm.maoamiga.ui.lugares;

import android.content.Context;

import pt.ubi.pdm.maoamiga.R;
import pt.ubi.pdm.maoamiga.data.entity.Lugar;
import pt.ubi.pdm.maoamiga.util.UtilInterface;

/**
 * Confirmação antes de eliminar um lugar. Diz quantos lembretes também vão ser apagados,
 * porque os lembretes por local deixam de fazer sentido sem o lugar.
 * Usada na lista de lugares e no ecrã de edição.
 */
final class ConfirmarEliminarLugar {

    private ConfirmarEliminarLugar() {
    }

    static void mostrar(Context context, Lugar lugar, int totalLembretes, Runnable aoConfirmar) {
        String mensagem = totalLembretes == 0
                ? context.getString(R.string.eliminar_lugar_mensagem, lugar.nome)
                : context.getResources().getQuantityString(R.plurals.eliminar_lugar_com_lembretes,
                totalLembretes, lugar.nome, totalLembretes);
        UtilInterface.confirmarEliminacao(context, R.string.eliminar_lugar_titulo, mensagem, aoConfirmar);
    }
}
