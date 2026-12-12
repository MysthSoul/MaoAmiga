package pt.ubi.pdm.maoamiga.ui.cuidador;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;

import org.osmdroid.util.GeoPoint;

import java.util.ArrayList;
import java.util.List;

import pt.ubi.pdm.maoamiga.R;
import pt.ubi.pdm.maoamiga.data.entity.Lembrete;
import pt.ubi.pdm.maoamiga.data.entity.Lugar;
import pt.ubi.pdm.maoamiga.databinding.ActivityPacienteBinding;
import pt.ubi.pdm.maoamiga.remoto.ConversorRemoto;
import pt.ubi.pdm.maoamiga.ui.comum.Mapa;
import pt.ubi.pdm.maoamiga.ui.inicio.OcorrenciaAdapter;
import pt.ubi.pdm.maoamiga.ui.lembretes.EditarLembreteActivity;
import pt.ubi.pdm.maoamiga.ui.lembretes.LembreteAdapter;
import pt.ubi.pdm.maoamiga.util.UtilInterface;

/**
 * Cuidador: o dia de um paciente. Mostra os lembretes sem resposta, o que tinha para hoje
 * (feito ou não), os lugares dos lembretes por local num mapa e todos os lembretes,
 * que o cuidador pode criar, alterar, pausar e eliminar.
 */
public class PacienteActivity extends AppCompatActivity {

    private static final String EXTRA_PACIENTE_ID = "pt.ubi.pdm.maoamiga.EXTRA_PACIENTE_ID";
    private static final String EXTRA_NOME = "pt.ubi.pdm.maoamiga.EXTRA_NOME_PACIENTE";

    public static Intent criarIntent(Context context, String pacienteId, String nome) {
        return new Intent(context, PacienteActivity.class)
                .putExtra(EXTRA_PACIENTE_ID, pacienteId)
                .putExtra(EXTRA_NOME, nome);
    }

    private ActivityPacienteBinding binding;
    private PacienteViewModel viewModel;
    private String pacienteId;
    private String nome;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        pacienteId = getIntent().getStringExtra(EXTRA_PACIENTE_ID);
        nome = getIntent().getStringExtra(EXTRA_NOME);
        if (pacienteId == null) {
            finish();
            return;
        }
        EdgeToEdge.enable(this);
        binding = ActivityPacienteBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        UtilInterface.aplicarInsets(binding.getRoot());

        setSupportActionBar(binding.toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }
        setTitle(nome);

        viewModel = new ViewModelProvider(this).get(PacienteViewModel.class);
        viewModel.iniciar(pacienteId);
        prepararAlertas();
        prepararHoje();
        prepararMapa();
        prepararLembretes();
        binding.botaoAdicionar.setOnClickListener(v ->
                startActivity(EditarLembreteActivity.criarIntentCuidador(this, pacienteId, null)));
    }

    private void prepararAlertas() {
        AlertaAdapter adapter = new AlertaAdapter(viewModel::marcarVisto);
        binding.listaAlertas.setLayoutManager(new LinearLayoutManager(this));
        binding.listaAlertas.setAdapter(adapter);
        viewModel.getAlertas().observe(this, alertas -> {
            adapter.submitList(alertas);
            binding.cartaoAlertas.setVisibility(alertas.isEmpty() ? View.GONE : View.VISIBLE);
        });
    }

    private void prepararHoje() {
        // Tocar numa linha de hoje abre o lembrete, como na lista de lembretes
        OcorrenciaAdapter adapter = new OcorrenciaAdapter(ocorrencia -> abrir(ocorrencia.lembrete));
        adapter.mostrarEstado();
        binding.listaHoje.setLayoutManager(new LinearLayoutManager(this));
        binding.listaHoje.setAdapter(adapter);
        viewModel.getLugares().observe(this, adapter::definirLugares);
        viewModel.getAgenda().observe(this, agenda -> {
            adapter.submitList(agenda.getTodas());
            binding.textoHojeVazio.setVisibility(agenda.isVazia() ? View.VISIBLE : View.GONE);
            binding.textoProgresso.setText(getString(R.string.progresso_paciente,
                    agenda.getFeitas(), agenda.getTotal()));
            binding.textoProgresso.setVisibility(agenda.getTotal() == 0 ? View.GONE : View.VISIBLE);
        });
    }

    /** Mapa com os lugares dos lembretes por local (o mesmo lugar usado em vários lembretes aparece uma vez). */
    private void prepararMapa() {
        Mapa.preparar(binding.mapaLugares.mapa);
        viewModel.getLugares().observe(this, lugares -> {
            List<Lugar> unicos = new ArrayList<>();
            for (Lugar lugar : lugares) {
                boolean repetido = false;
                for (Lugar outro : unicos) {
                    if (ConversorRemoto.mesmoLugar(lugar, outro)) {
                        repetido = true;
                        break;
                    }
                }
                if (!repetido) {
                    unicos.add(lugar);
                }
            }
            int visibilidade = unicos.isEmpty() ? View.GONE : View.VISIBLE;
            binding.tituloLugares.setVisibility(visibilidade);
            binding.mapaLugares.getRoot().setVisibility(visibilidade);
            binding.mapaLugares.mapa.getOverlays().clear();
            List<GeoPoint> pontos = new ArrayList<>();
            for (Lugar lugar : unicos) {
                Mapa.desenharLugar(binding.mapaLugares.mapa, lugar);
                pontos.add(new GeoPoint(lugar.latitude, lugar.longitude));
            }
            Mapa.mostrarTodos(binding.mapaLugares.mapa, pontos);
            binding.mapaLugares.mapa.invalidate();
        });
    }

    private void prepararLembretes() {
        LembreteAdapter adapter = new LembreteAdapter(new LembreteAdapter.Ouvinte() {
            @Override
            public void aoAbrir(Lembrete lembrete) {
                abrir(lembrete);
            }

            @Override
            public void aoEliminar(Lembrete lembrete) {
                UtilInterface.confirmarEliminacao(PacienteActivity.this, R.string.eliminar_lembrete_titulo,
                        getString(R.string.eliminar_lembrete_paciente_mensagem, lembrete.titulo, nome),
                        () -> viewModel.eliminar(lembrete));
            }

            @Override
            public void aoAlterarAtivo(Lembrete lembrete, boolean ativo) {
                viewModel.definirAtivo(lembrete, ativo);
            }
        });
        binding.listaLembretes.setLayoutManager(new LinearLayoutManager(this));
        binding.listaLembretes.setAdapter(adapter);
        viewModel.getLugares().observe(this, adapter::definirLugares);
        viewModel.getLembretes().observe(this, lembretes -> {
            adapter.submitList(lembretes);
            binding.textoLembretesVazio.setVisibility(lembretes.isEmpty() ? View.VISIBLE : View.GONE);
        });
    }

    private void abrir(Lembrete lembrete) {
        startActivity(EditarLembreteActivity.criarIntentCuidador(this, pacienteId, lembrete.idRemoto));
    }

    private void confirmarDeixarDeAcompanhar() {
        UtilInterface.confirmar(this, R.string.deixar_de_acompanhar,
                getString(R.string.deixar_de_acompanhar_mensagem, nome), R.string.deixar_de_acompanhar,
                () -> {
                    viewModel.deixarDeAcompanhar();
                    finish();
                });
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_paciente, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == R.id.acao_deixar_de_acompanhar) {
            confirmarDeixarDeAcompanhar();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    // ---------- Ciclo de vida do mapa ----------

    @Override
    protected void onResume() {
        super.onResume();
        if (binding != null) {
            binding.mapaLugares.mapa.onResume();
        }
    }

    @Override
    protected void onPause() {
        if (binding != null) {
            binding.mapaLugares.mapa.onPause();
        }
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        if (binding != null) {
            binding.mapaLugares.mapa.onDetach();
        }
        super.onDestroy();
    }

    @Override
    public boolean onSupportNavigateUp() {
        getOnBackPressedDispatcher().onBackPressed();
        return true;
    }
}
