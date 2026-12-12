package pt.ubi.pdm.maoamiga.ui.perfil;

import android.content.Context;
import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import pt.ubi.pdm.maoamiga.R;
import pt.ubi.pdm.maoamiga.data.entity.Registo;
import pt.ubi.pdm.maoamiga.data.model.RegistoComTitulo;
import pt.ubi.pdm.maoamiga.databinding.ItemRegistoBinding;
import pt.ubi.pdm.maoamiga.util.FormatoLembrete;

public class RegistoAdapter extends ListAdapter<RegistoComTitulo, RegistoAdapter.RegistoViewHolder> {

    private static final DiffUtil.ItemCallback<RegistoComTitulo> DIFERENCAS = new DiffUtil.ItemCallback<RegistoComTitulo>() {
        @Override
        public boolean areItemsTheSame(@NonNull RegistoComTitulo antigo, @NonNull RegistoComTitulo novo) {
            return antigo.registo.id == novo.registo.id;
        }

        @Override
        public boolean areContentsTheSame(@NonNull RegistoComTitulo antigo, @NonNull RegistoComTitulo novo) {
            // Os registos nunca são alterados depois de criados
            return antigo.registo.id == novo.registo.id;
        }
    };

    public RegistoAdapter() {
        super(DIFERENCAS);
    }

    @NonNull
    @Override
    public RegistoViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new RegistoViewHolder(ItemRegistoBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull RegistoViewHolder holder, int position) {
        RegistoComTitulo item = getItem(position);
        Context context = holder.itemView.getContext();
        ItemRegistoBinding b = holder.binding;
        boolean feito = item.registo.estado == Registo.ESTADO_FEITO;

        b.textoTitulo.setText(item.titulo);
        b.textoDetalhe.setText(context.getString(feito ? R.string.historico_feito : R.string.historico_adiado,
                FormatoLembrete.formatarDataHora(context, item.registo.dataHoraResposta)));
        b.imagemEstado.setImageResource(feito ? R.drawable.ic_visto_tinta : R.drawable.ic_hora);
        b.imagemEstado.setImageTintList(ColorStateList.valueOf(
                ContextCompat.getColor(context, feito ? R.color.menta_texto : R.color.manteiga_texto)));
        b.imagemEstado.setBackgroundTintList(ColorStateList.valueOf(
                ContextCompat.getColor(context, feito ? R.color.menta : R.color.manteiga)));
    }

    static class RegistoViewHolder extends RecyclerView.ViewHolder {
        final ItemRegistoBinding binding;

        RegistoViewHolder(ItemRegistoBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}
