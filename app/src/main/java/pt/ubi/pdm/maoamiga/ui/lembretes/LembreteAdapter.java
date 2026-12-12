package pt.ubi.pdm.maoamiga.ui.lembretes;

import android.annotation.SuppressLint;
import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import pt.ubi.pdm.maoamiga.R;
import pt.ubi.pdm.maoamiga.data.entity.Lembrete;
import pt.ubi.pdm.maoamiga.data.entity.Lugar;
import pt.ubi.pdm.maoamiga.databinding.ItemLembreteBinding;
import pt.ubi.pdm.maoamiga.ui.comum.EstiloCategoria;
import pt.ubi.pdm.maoamiga.util.FormatoLembrete;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class LembreteAdapter extends ListAdapter<Lembrete, LembreteAdapter.LembreteViewHolder> {

    public interface Ouvinte {
        void aoAbrir(Lembrete lembrete);

        void aoEliminar(Lembrete lembrete);

        void aoAlterarAtivo(Lembrete lembrete, boolean ativo);
    }

    private static final DiffUtil.ItemCallback<Lembrete> DIFERENCAS = new DiffUtil.ItemCallback<Lembrete>() {
        @Override
        public boolean areItemsTheSame(@NonNull Lembrete antigo, @NonNull Lembrete novo) {
            return antigo.id == novo.id;
        }

        @Override
        public boolean areContentsTheSame(@NonNull Lembrete antigo, @NonNull Lembrete novo) {
            // Todas as alterações passam pelo repositório, que atualiza "atualizadoEm"
            return antigo.atualizadoEm == novo.atualizadoEm && antigo.ativo == novo.ativo;
        }
    };

    private final Ouvinte ouvinte;
    private final Map<Long, String> nomesLugares = new HashMap<>();

    public LembreteAdapter(Ouvinte ouvinte) {
        super(DIFERENCAS);
        this.ouvinte = ouvinte;
    }

    @SuppressLint("NotifyDataSetChanged") // o nome de um lugar pode aparecer em qualquer linha
    public void definirLugares(List<Lugar> lugares) {
        nomesLugares.clear();
        for (Lugar lugar : lugares) {
            nomesLugares.put(lugar.id, lugar.nome);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public LembreteViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new LembreteViewHolder(ItemLembreteBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull LembreteViewHolder holder, int position) {
        Lembrete lembrete = getItem(position);
        Context context = holder.itemView.getContext();
        ItemLembreteBinding b = holder.binding;

        EstiloCategoria.de(lembrete).aplicar(b.imagemIcone);
        b.textoHora.setText(lembrete.porLocal()
                ? context.getString(R.string.etiqueta_local)
                : FormatoLembrete.formatarHora(context, lembrete.dataHoraInicio));
        b.textoTitulo.setText(lembrete.titulo);
        String nomeLugar = lembrete.lugarId == null ? null : nomesLugares.get(lembrete.lugarId);
        b.textoDetalhe.setText(FormatoLembrete.descreverGatilho(context, lembrete, nomeLugar));
        b.textoEstado.setVisibility(lembrete.ativo ? View.GONE : View.VISIBLE);
        b.textoEstado.setText(R.string.estado_pausado);

        // Tirar o listener antes de mudar o estado, senão uma linha reciclada dispara-o
        b.interruptorAtivo.setOnCheckedChangeListener(null);
        b.interruptorAtivo.setChecked(lembrete.ativo);
        b.interruptorAtivo.setContentDescription(context.getString(R.string.descricao_ativo, lembrete.titulo));
        b.interruptorAtivo.setOnCheckedChangeListener((botao, marcado) -> ouvinte.aoAlterarAtivo(lembrete, marcado));

        holder.itemView.setAlpha(lembrete.ativo ? 1f : 0.65f);
        b.cartao.setOnClickListener(v -> ouvinte.aoAbrir(lembrete));
        b.botaoEliminar.setOnClickListener(v -> ouvinte.aoEliminar(lembrete));
    }

    static class LembreteViewHolder extends RecyclerView.ViewHolder {
        final ItemLembreteBinding binding;

        LembreteViewHolder(ItemLembreteBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}
