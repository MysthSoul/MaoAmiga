package pt.ubi.pdm.maoamiga.ui.lembretes;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.GridLayoutManager;

import pt.ubi.pdm.maoamiga.R;
import pt.ubi.pdm.maoamiga.data.entity.Lembrete;
import pt.ubi.pdm.maoamiga.databinding.FragmentListaBinding;
import pt.ubi.pdm.maoamiga.dominio.FiltroLembretes;
import pt.ubi.pdm.maoamiga.util.UtilInterface;

import com.google.android.material.snackbar.Snackbar;

/**
 * Lista de todos os lembretes, com interruptor para pausar e botão para eliminar.
 */
public class LembretesFragment extends Fragment {

    private FragmentListaBinding binding;
    private LembretesViewModel viewModel;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentListaBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(this).get(LembretesViewModel.class);

        binding.textoTitulo.setText(R.string.titulo_lembretes);
        binding.botaoAdicionar.setText(R.string.novo_lembrete);
        configurarFiltros();

        // 1 coluna no telemóvel ao alto; mais em horizontal e em tablets (res/values-*/integers.xml)
        int colunas = getResources().getInteger(R.integer.colunas_lista);
        binding.lista.setLayoutManager(new GridLayoutManager(requireContext(), colunas));

        LembreteAdapter adapter = new LembreteAdapter(new LembreteAdapter.Ouvinte() {
            @Override
            public void aoAbrir(Lembrete lembrete) {
                startActivity(EditarLembreteActivity.criarIntent(requireContext(), lembrete.id));
            }

            @Override
            public void aoEliminar(Lembrete lembrete) {
                confirmarEliminacao(lembrete);
            }

            @Override
            public void aoAlterarAtivo(Lembrete lembrete, boolean ativo) {
                viewModel.definirAtivo(lembrete, ativo);
            }
        });
        binding.lista.setAdapter(adapter);

        viewModel.getLugares().observe(getViewLifecycleOwner(), adapter::definirLugares);
        viewModel.getLembretes().observe(getViewLifecycleOwner(), lembretes -> {
            adapter.submitList(lembretes);
            binding.textoVazio.setText(viewModel.filtroEscondeTudo()
                    ? R.string.lista_filtro_vazia : R.string.lista_lembretes_vazia);
            binding.textoVazio.setVisibility(lembretes.isEmpty() ? View.VISIBLE : View.GONE);
        });

        binding.botaoAdicionar.setOnClickListener(v ->
                startActivity(EditarLembreteActivity.criarIntent(requireContext(), 0)));
    }

    private void configurarFiltros() {
        binding.painelFiltros.setVisibility(View.VISIBLE);
        binding.grupoFiltros.setOnCheckedStateChangeListener((grupo, ids) -> {
            int escolhido = grupo.getCheckedChipId();
            if (escolhido == R.id.filtro_medicacao) {
                viewModel.escolherFiltro(FiltroLembretes.MEDICACAO);
            } else if (escolhido == R.id.filtro_consultas) {
                viewModel.escolherFiltro(FiltroLembretes.CONSULTAS);
            } else if (escolhido == R.id.filtro_locais) {
                viewModel.escolherFiltro(FiltroLembretes.LOCAIS);
            } else {
                viewModel.escolherFiltro(FiltroLembretes.TODOS);
            }
        });
    }

    private void confirmarEliminacao(Lembrete lembrete) {
        UtilInterface.confirmarEliminacao(requireContext(),
                R.string.eliminar_lembrete_titulo,
                getString(R.string.eliminar_lembrete_mensagem, lembrete.titulo),
                () -> {
                    viewModel.eliminar(lembrete);
                    if (binding != null) {
                        Snackbar.make(binding.getRoot(), R.string.lembrete_eliminado, Snackbar.LENGTH_SHORT).show();
                    }
                });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
