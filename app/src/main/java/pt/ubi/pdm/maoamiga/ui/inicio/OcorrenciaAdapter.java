package pt.ubi.pdm.maoamiga.ui.inicio;

import android.annotation.SuppressLint;
import android.content.Context;
import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import pt.ubi.pdm.maoamiga.R;
import pt.ubi.pdm.maoamiga.data.entity.Lugar;
import pt.ubi.pdm.maoamiga.databinding.ItemOcorrenciaBinding;
import pt.ubi.pdm.maoamiga.dominio.Ocorrencia;
import pt.ubi.pdm.maoamiga.ui.comum.EstiloCategoria;
import pt.ubi.pdm.maoamiga.util.FormatoLembrete;
import pt.ubi.pdm.maoamiga.util.Resposta;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Lista "Mais tarde hoje": uma linha por ocorrência (por hora ou por local).
 * Também usada no ecrã do cuidador, com o estado de cada ocorrência (mostrarEstado).
 */
public class OcorrenciaAdapter extends ListAdapter<Ocorrencia, OcorrenciaAdapter.OcorrenciaViewHolder> {

    private static final DiffUtil.ItemCallback<Ocorrencia> DIFERENCAS = new DiffUtil.ItemCallback<Ocorrencia>() {
        @Override
        public boolean areItemsTheSame(@NonNull Ocorrencia antiga, @NonNull Ocorrencia nova) {
            return antiga.lembrete.id == nova.lembrete.id && antiga.instante == nova.instante;
        }

        @Override
        public boolean areContentsTheSame(@NonNull Ocorrencia antiga, @NonNull Ocorrencia nova) {
            return antiga.feita == nova.feita && antiga.lembrete.atualizadoEm == nova.lembrete.atualizadoEm;
        }
    };

    private final Resposta<Ocorrencia> aoTocar;
    private final Map<Long, String> nomesLugares = new HashMap<>();
    /** No ecrã do cuidador cada linha diz se já foi feita, em vez da descrição. */
    private boolean mostrarEstado;

    public OcorrenciaAdapter(Resposta<Ocorrencia> aoTocar) {
        super(DIFERENCAS);
        this.aoTocar = aoTocar;
    }

    public void mostrarEstado() {
        mostrarEstado = true;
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
    public OcorrenciaViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new OcorrenciaViewHolder(ItemOcorrenciaBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull OcorrenciaViewHolder holder, int position) {
        Ocorrencia ocorrencia = getItem(position);
        Context context = holder.itemView.getContext();
        ItemOcorrenciaBinding b = holder.binding;

        EstiloCategoria.de(ocorrencia.lembrete).aplicar(b.imagemIcone);
        b.textoTitulo.setText(ocorrencia.lembrete.titulo);

        if (ocorrencia.porLocal()) {
            String lugar = ocorrencia.lembrete.lugarId == null ? null : nomesLugares.get(ocorrencia.lembrete.lugarId);
            b.textoDetalhe.setText(FormatoLembrete.descreverGatilho(context, ocorrencia.lembrete, lugar));
            b.textoLado.setText(R.string.etiqueta_local);
        } else if (mostrarEstado) {
            b.textoDetalhe.setText(ocorrencia.feita ? R.string.estado_feito
                    : ocorrencia.emAtraso(System.currentTimeMillis()) ? R.string.estado_sem_resposta
                    : R.string.estado_por_fazer);
            b.textoLado.setText(FormatoLembrete.formatarHora(context, ocorrencia.instante));
        } else {
            String descricao = ocorrencia.lembrete.descricao;
            b.textoDetalhe.setText(descricao != null ? descricao
                    : FormatoLembrete.nomeCategoria(context, ocorrencia.lembrete.categoria));
            b.textoLado.setText(FormatoLembrete.formatarHora(context, ocorrencia.instante));
        }
        holder.itemView.setOnClickListener(v -> aoTocar.receber(ocorrencia));
    }

    static class OcorrenciaViewHolder extends RecyclerView.ViewHolder {
        final ItemOcorrenciaBinding binding;

        OcorrenciaViewHolder(ItemOcorrenciaBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}
