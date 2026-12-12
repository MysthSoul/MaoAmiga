package pt.ubi.pdm.maoamiga.ui.comum;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import pt.ubi.pdm.maoamiga.R;
import pt.ubi.pdm.maoamiga.databinding.ItemPessoaBinding;
import pt.ubi.pdm.maoamiga.util.Resposta;

/**
 * Lista de pessoas com inicial, nome e botão de remover. Serve os cuidadores no Perfil do
 * paciente e os pacientes no ecrã do cuidador.
 */
public class PessoaAdapter extends ListAdapter<PessoaAdapter.Pessoa, PessoaAdapter.PessoaViewHolder> {

    public static final class Pessoa {
        public final String id;
        public final String nome;

        public Pessoa(String id, String nome) {
            this.id = id;
            this.nome = nome;
        }
    }

    private static final DiffUtil.ItemCallback<Pessoa> DIFERENCAS = new DiffUtil.ItemCallback<Pessoa>() {
        @Override
        public boolean areItemsTheSame(@NonNull Pessoa antiga, @NonNull Pessoa nova) {
            return antiga.id.equals(nova.id);
        }

        @Override
        public boolean areContentsTheSame(@NonNull Pessoa antiga, @NonNull Pessoa nova) {
            return antiga.nome.equals(nova.nome);
        }
    };

    private final Resposta<Pessoa> aoTocar;
    private final Resposta<Pessoa> aoRemover;

    /** @param aoTocar null se tocar na linha não fizer nada */
    public PessoaAdapter(Resposta<Pessoa> aoTocar, Resposta<Pessoa> aoRemover) {
        super(DIFERENCAS);
        this.aoTocar = aoTocar;
        this.aoRemover = aoRemover;
    }

    @NonNull
    @Override
    public PessoaViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new PessoaViewHolder(ItemPessoaBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull PessoaViewHolder holder, int position) {
        Pessoa pessoa = getItem(position);
        ItemPessoaBinding b = holder.binding;
        b.textoNome.setText(pessoa.nome);
        b.textoInicial.setText(pessoa.nome.isEmpty() ? "" : pessoa.nome.substring(0, 1).toUpperCase());
        b.botaoRemover.setContentDescription(
                holder.itemView.getContext().getString(R.string.descricao_remover_pessoa, pessoa.nome));
        b.botaoRemover.setOnClickListener(v -> aoRemover.receber(pessoa));
        if (aoTocar != null) {
            b.textoDetalhe.setVisibility(View.VISIBLE);
            b.textoDetalhe.setText(R.string.toca_para_ver_o_dia);
            holder.itemView.setOnClickListener(v -> aoTocar.receber(pessoa));
        }
    }

    static class PessoaViewHolder extends RecyclerView.ViewHolder {
        final ItemPessoaBinding binding;

        PessoaViewHolder(ItemPessoaBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}
