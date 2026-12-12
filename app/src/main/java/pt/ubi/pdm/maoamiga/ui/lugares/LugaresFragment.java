package pt.ubi.pdm.maoamiga.ui.lugares;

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
import pt.ubi.pdm.maoamiga.data.entity.Lugar;
import pt.ubi.pdm.maoamiga.databinding.FragmentListaBinding;
import pt.ubi.pdm.maoamiga.databinding.VistaMapaBinding;
import pt.ubi.pdm.maoamiga.ui.comum.Mapa;

import com.google.android.material.snackbar.Snackbar;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.overlay.Marker;

import java.util.ArrayList;
import java.util.List;

/**
 * Lugares guardados, usados nos lembretes por local.
 */
public class LugaresFragment extends Fragment {

    private FragmentListaBinding binding;
    private VistaMapaBinding mapa;
    private LugaresViewModel viewModel;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentListaBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(this).get(LugaresViewModel.class);

        binding.textoTitulo.setText(R.string.titulo_lugares);
        binding.textoSubtitulo.setText(R.string.subtitulo_lugares);
        binding.textoSubtitulo.setVisibility(View.VISIBLE);
        binding.textoVazio.setText(R.string.lista_lugares_vazia);
        binding.botaoAdicionar.setText(R.string.novo_lugar);

        int colunas = getResources().getInteger(R.integer.colunas_lista);
        binding.lista.setLayoutManager(new GridLayoutManager(requireContext(), colunas));

        LugarAdapter adapter = new LugarAdapter(new LugarAdapter.Ouvinte() {
            @Override
            public void aoAbrir(Lugar lugar) {
                startActivity(EditarLugarActivity.criarIntent(requireContext(), lugar.id));
            }

            @Override
            public void aoEliminar(Lugar lugar) {
                confirmarEliminacao(lugar);
            }
        });
        binding.lista.setAdapter(adapter);

        mapa = VistaMapaBinding.bind(binding.stubMapa.inflate());
        Mapa.preparar(mapa.mapa);

        viewModel.getLugares().observe(getViewLifecycleOwner(), lugares -> {
            adapter.submitList(lugares);
            binding.textoVazio.setVisibility(lugares.isEmpty() ? View.VISIBLE : View.GONE);
            mostrarNoMapa(lugares);
        });

        binding.botaoAdicionar.setOnClickListener(v ->
                startActivity(EditarLugarActivity.criarIntent(requireContext(), 0)));
    }

    /** Um marcador e o círculo da zona de aviso por lugar; tocar no marcador abre o lugar. */
    private void mostrarNoMapa(List<Lugar> lugares) {
        mapa.getRoot().setVisibility(lugares.isEmpty() ? View.GONE : View.VISIBLE);
        mapa.mapa.getOverlays().clear();
        List<GeoPoint> pontos = new ArrayList<>();
        for (Lugar lugar : lugares) {
            Marker marcador = Mapa.desenharLugar(mapa.mapa, lugar);
            marcador.setOnMarkerClickListener((m, vista) -> {
                startActivity(EditarLugarActivity.criarIntent(requireContext(), lugar.id));
                return true;
            });
            pontos.add(new GeoPoint(lugar.latitude, lugar.longitude));
        }
        Mapa.mostrarTodos(mapa.mapa, pontos);
        mapa.mapa.invalidate();
    }

    @Override
    public void onResume() {
        super.onResume();
        if (mapa != null) {
            mapa.mapa.onResume();
        }
    }

    @Override
    public void onPause() {
        if (mapa != null) {
            mapa.mapa.onPause();
        }
        super.onPause();
    }

    private void confirmarEliminacao(Lugar lugar) {
        viewModel.contarLembretes(lugar, total -> {
            if (binding == null) {
                return; // o ecrã foi fechado entretanto
            }
            ConfirmarEliminarLugar.mostrar(requireContext(), lugar, total, () -> {
                viewModel.eliminar(lugar);
                if (binding != null) {
                    Snackbar.make(binding.getRoot(), R.string.lugar_eliminado, Snackbar.LENGTH_SHORT).show();
                }
            });
        });
    }

    @Override
    public void onDestroyView() {
        if (mapa != null) {
            mapa.mapa.onDetach();
            mapa = null;
        }
        super.onDestroyView();
        binding = null;
    }
}
