package pt.ubi.pdm.maoamiga.ui.lugares;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import pt.ubi.pdm.maoamiga.R;
import pt.ubi.pdm.maoamiga.data.entity.Lugar;
import pt.ubi.pdm.maoamiga.databinding.ItemLugarBinding;

public class LugarAdapter extends ListAdapter<Lugar, LugarAdapter.LugarViewHolder> {

    public interface Ouvinte {
        void aoAbrir(Lugar lugar);

        void aoEliminar(Lugar lugar);
    }

    private static final DiffUtil.ItemCallback<Lugar> DIFERENCAS = new DiffUtil.ItemCallback<Lugar>() {
        @Override
        public boolean areItemsTheSame(@NonNull Lugar antigo, @NonNull Lugar novo) {
            return antigo.id == novo.id;
        }

        @Override
        public boolean areContentsTheSame(@NonNull Lugar antigo, @NonNull Lugar novo) {
            return antigo.nome.equals(novo.nome)
                    && antigo.latitude == novo.latitude
                    && antigo.longitude == novo.longitude
                    && java.util.Objects.equals(antigo.morada, novo.morada)
                    && antigo.raioMetros == novo.raioMetros;
        }
    };

    private final Ouvinte ouvinte;

    public LugarAdapter(Ouvinte ouvinte) {
        super(DIFERENCAS);
        this.ouvinte = ouvinte;
    }

    @NonNull
    @Override
    public LugarViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new LugarViewHolder(ItemLugarBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull LugarViewHolder holder, int position) {
        Lugar lugar = getItem(position);
        Context context = holder.itemView.getContext();
        ItemLugarBinding b = holder.binding;
        b.textoNome.setText(lugar.nome);
        b.textoMorada.setText(lugar.morada != null ? lugar.morada : context.getString(R.string.morada_desconhecida));
        b.textoRaio.setText(context.getString(R.string.formato_raio, lugar.raioMetros));
        holder.itemView.setOnClickListener(v -> ouvinte.aoAbrir(lugar));
        b.botaoEliminar.setOnClickListener(v -> ouvinte.aoEliminar(lugar));
    }

    static class LugarViewHolder extends RecyclerView.ViewHolder {
        final ItemLugarBinding binding;

        LugarViewHolder(ItemLugarBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}
