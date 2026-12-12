package pt.ubi.pdm.maoamiga.ui.cuidador;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import pt.ubi.pdm.maoamiga.R;
import pt.ubi.pdm.maoamiga.databinding.ItemAlertaBinding;
import pt.ubi.pdm.maoamiga.remoto.CuidadorRepository;
import pt.ubi.pdm.maoamiga.util.FormatoLembrete;
import pt.ubi.pdm.maoamiga.util.Resposta;

/** Lembretes sem resposta, cada um com o botão "Visto" para o tirar da lista. */
public class AlertaAdapter extends ListAdapter<CuidadorRepository.Alerta, AlertaAdapter.AlertaViewHolder> {

    private static final DiffUtil.ItemCallback<CuidadorRepository.Alerta> DIFERENCAS =
            new DiffUtil.ItemCallback<CuidadorRepository.Alerta>() {
                @Override
                public boolean areItemsTheSame(@NonNull CuidadorRepository.Alerta antigo,
                                               @NonNull CuidadorRepository.Alerta novo) {
                    return antigo.id.equals(novo.id);
                }

                @Override
                public boolean areContentsTheSame(@NonNull CuidadorRepository.Alerta antigo,
                                                  @NonNull CuidadorRepository.Alerta novo) {
                    return antigo.previsto == novo.previsto;
                }
            };

    private final Resposta<CuidadorRepository.Alerta> aoMarcarVisto;

    public AlertaAdapter(Resposta<CuidadorRepository.Alerta> aoMarcarVisto) {
        super(DIFERENCAS);
        this.aoMarcarVisto = aoMarcarVisto;
    }

    @NonNull
    @Override
    public AlertaViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new AlertaViewHolder(ItemAlertaBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull AlertaViewHolder holder, int position) {
        CuidadorRepository.Alerta alerta = getItem(position);
        Context context = holder.itemView.getContext();
        holder.binding.textoTitulo.setText(alerta.titulo);
        holder.binding.textoDetalhe.setText(context.getString(R.string.alerta_detalhe,
                FormatoLembrete.formatarDataHora(context, alerta.previsto)));
        holder.binding.botaoVisto.setOnClickListener(v -> aoMarcarVisto.receber(alerta));
    }

    static class AlertaViewHolder extends RecyclerView.ViewHolder {
        final ItemAlertaBinding binding;

        AlertaViewHolder(ItemAlertaBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}
