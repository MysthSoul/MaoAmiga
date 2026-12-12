package pt.ubi.pdm.maoamiga.ui.inicio;

import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;

import pt.ubi.pdm.maoamiga.R;
import pt.ubi.pdm.maoamiga.alarmes.GestorAlarmes;
import pt.ubi.pdm.maoamiga.data.entity.Registo;
import pt.ubi.pdm.maoamiga.databinding.FragmentInicioBinding;
import pt.ubi.pdm.maoamiga.dominio.AgendaDoDia;
import pt.ubi.pdm.maoamiga.dominio.Ocorrencia;
import pt.ubi.pdm.maoamiga.ui.PrincipalActivity;
import pt.ubi.pdm.maoamiga.ui.lembretes.EditarLembreteActivity;
import pt.ubi.pdm.maoamiga.util.FormatoLembrete;

import com.google.android.material.snackbar.Snackbar;

import java.util.List;

/**
 * Ecrã "Hoje": o próximo lembrete em destaque, com as duas ações à mão,
 * o progresso do dia e o que falta fazer mais tarde.
 */
public class InicioFragment extends Fragment {

    private FragmentInicioBinding binding;
    private InicioViewModel viewModel;
    private OcorrenciaAdapter adapter;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentInicioBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(this).get(InicioViewModel.class);

        adapter = new OcorrenciaAdapter(this::abrirLembrete);
        binding.listaMaisTarde.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.listaMaisTarde.setAdapter(adapter);

        binding.botaoNovo.setOnClickListener(v ->
                startActivity(EditarLembreteActivity.criarIntent(requireContext(), 0)));
        binding.botaoVerTodos.setOnClickListener(v -> {
            if (requireActivity() instanceof PrincipalActivity) {
                ((PrincipalActivity) requireActivity()).abrirSeparador(R.id.nav_lembretes);
            }
        });

        viewModel.getLugares().observe(getViewLifecycleOwner(), adapter::definirLugares);
        viewModel.getAgenda().observe(getViewLifecycleOwner(), this::mostrar);
    }

    @Override
    public void onResume() {
        super.onResume();
        long agora = System.currentTimeMillis();
        binding.textoSaudacao.setText(FormatoLembrete.saudacao(requireContext(), agora));
        binding.textoNome.setText(viewModel.getNome());
        // Atualiza "em atraso" e muda de dia se for preciso
        viewModel.atualizarDia();
    }

    private void mostrar(AgendaDoDia agenda) {
        mostrarDestaque(agenda.getDestaque(), agenda);
        mostrarProgresso(agenda);

        List<Ocorrencia> maisTarde = agenda.getMaisTarde();
        adapter.submitList(maisTarde);
        boolean temMaisTarde = !maisTarde.isEmpty();
        binding.textoMaisTarde.setVisibility(temMaisTarde ? View.VISIBLE : View.GONE);
        binding.listaMaisTarde.setVisibility(temMaisTarde ? View.VISIBLE : View.GONE);
    }

    private void mostrarDestaque(@Nullable Ocorrencia destaque, AgendaDoDia agenda) {
        binding.cartaoDestaque.setVisibility(destaque != null ? View.VISIBLE : View.GONE);
        binding.cartaoVazio.setVisibility(destaque == null ? View.VISIBLE : View.GONE);
        if (destaque == null) {
            boolean tudoFeito = agenda.getTotal() > 0;
            binding.textoVazioTitulo.setText(tudoFeito ? R.string.hoje_tudo_feito_titulo : R.string.hoje_vazio_titulo);
            binding.textoVazioDetalhe.setText(tudoFeito ? R.string.hoje_tudo_feito_detalhe : R.string.hoje_vazio_detalhe);
            return;
        }

        long agora = System.currentTimeMillis();
        boolean emAtraso = destaque.emAtraso(agora);
        String hora = FormatoLembrete.formatarHora(requireContext(), destaque.instante);
        binding.textoEtiqueta.setText(getString(emAtraso ? R.string.etiqueta_em_atraso : R.string.etiqueta_a_seguir, hora));
        binding.textoDestaqueTitulo.setText(destaque.lembrete.titulo);
        String descricao = destaque.lembrete.descricao;
        binding.textoDestaqueDescricao.setText(descricao);
        binding.textoDestaqueDescricao.setVisibility(TextUtils.isEmpty(descricao) ? View.GONE : View.VISIBLE);

        binding.botaoFeito.setText(FormatoLembrete.rotuloFeito(requireContext(), destaque.lembrete));
        binding.botaoFeito.setOnClickListener(v -> {
            viewModel.responder(destaque, Registo.ESTADO_FEITO);
            Snackbar.make(binding.getRoot(), R.string.marcado_como_feito, Snackbar.LENGTH_SHORT).show();
        });

        // Só se adia o que já está a tocar; um lembrete futuro ainda não tem nada para adiar
        binding.botaoAdiar.setVisibility(emAtraso ? View.VISIBLE : View.GONE);
        binding.botaoAdiar.setText(getString(R.string.acao_adiar, GestorAlarmes.MINUTOS_ADIAR));
        binding.botaoAdiar.setOnClickListener(v -> {
            viewModel.responder(destaque, Registo.ESTADO_ADIADO);
            Snackbar.make(binding.getRoot(), getString(R.string.adiado_mensagem, GestorAlarmes.MINUTOS_ADIAR),
                    Snackbar.LENGTH_SHORT).show();
        });
    }

    private void mostrarProgresso(AgendaDoDia agenda) {
        boolean temHoje = agenda.getTotal() > 0;
        binding.cartaoProgresso.setVisibility(temHoje ? View.VISIBLE : View.GONE);
        if (!temHoje) {
            return;
        }
        binding.textoProgresso.setText(getString(R.string.progresso_feitos, agenda.getFeitas(), agenda.getTotal()));
        binding.textoFaltam.setText(agenda.getEmFalta() == 0
                ? getString(R.string.progresso_completo)
                : getResources().getQuantityString(R.plurals.progresso_faltam, agenda.getEmFalta(), agenda.getEmFalta()));
        binding.barraProgresso.setMax(agenda.getTotal());
        binding.barraProgresso.setProgressCompat(agenda.getFeitas(), true);
    }

    private void abrirLembrete(Ocorrencia ocorrencia) {
        startActivity(EditarLembreteActivity.criarIntent(requireContext(), ocorrencia.lembrete.id));
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
