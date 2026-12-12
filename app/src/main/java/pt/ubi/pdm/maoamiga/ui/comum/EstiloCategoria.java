package pt.ubi.pdm.maoamiga.ui.comum;

import android.content.res.ColorStateList;
import android.widget.ImageView;

import androidx.annotation.ColorRes;
import androidx.annotation.DrawableRes;
import androidx.core.content.ContextCompat;

import pt.ubi.pdm.maoamiga.R;
import pt.ubi.pdm.maoamiga.data.entity.Lembrete;

/**
 * Ícone e cores de cada tipo de lembrete, iguais em todos os ecrãs:
 * azul = medicação, lilás = consulta, amarelo = tarefa, verde = compras e lembretes por local.
 */
public final class EstiloCategoria {

    @DrawableRes
    public final int icone;
    @ColorRes
    public final int fundo;
    @ColorRes
    public final int cor;

    private EstiloCategoria(@DrawableRes int icone, @ColorRes int fundo, @ColorRes int cor) {
        this.icone = icone;
        this.fundo = fundo;
        this.cor = cor;
    }

    public static EstiloCategoria de(Lembrete lembrete) {
        if (lembrete.porLocal()) {
            return new EstiloCategoria(R.drawable.ic_lugar, R.color.menta, R.color.menta_texto);
        }
        switch (lembrete.categoria) {
            case Lembrete.CATEGORIA_MEDICACAO:
                return new EstiloCategoria(R.drawable.ic_medicacao, R.color.azul_suave, R.color.azul_texto);
            case Lembrete.CATEGORIA_CONSULTA:
                return new EstiloCategoria(R.drawable.ic_consulta, R.color.lilas, R.color.lilas_texto);
            case Lembrete.CATEGORIA_TAREFA:
                return new EstiloCategoria(R.drawable.ic_tarefa, R.color.manteiga, R.color.manteiga_texto);
            case Lembrete.CATEGORIA_COMPRAS:
                return new EstiloCategoria(R.drawable.ic_compras, R.color.menta, R.color.menta_texto);
            default:
                return new EstiloCategoria(R.drawable.ic_outro, R.color.neutro, R.color.neutro_texto);
        }
    }

    /** Aplica o estilo a um ImageView com fundo redondo (@drawable/circulo). */
    public void aplicar(ImageView vista) {
        vista.setImageResource(icone);
        vista.setImageTintList(ColorStateList.valueOf(ContextCompat.getColor(vista.getContext(), cor)));
        vista.setBackgroundTintList(ColorStateList.valueOf(ContextCompat.getColor(vista.getContext(), fundo)));
    }
}
