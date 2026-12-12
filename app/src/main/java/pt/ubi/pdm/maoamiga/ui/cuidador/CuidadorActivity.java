package pt.ubi.pdm.maoamiga.ui.cuidador;

import android.Manifest;
import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;

import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;

import pt.ubi.pdm.maoamiga.R;
import pt.ubi.pdm.maoamiga.alarmes.Notificacoes;
import pt.ubi.pdm.maoamiga.databinding.ActivityCuidadorBinding;
import pt.ubi.pdm.maoamiga.remoto.ContaCuidador;
import pt.ubi.pdm.maoamiga.remoto.CuidadorRepository;
import pt.ubi.pdm.maoamiga.remoto.Trabalhos;
import pt.ubi.pdm.maoamiga.ui.comum.PessoaAdapter;
import pt.ubi.pdm.maoamiga.ui.entrada.EntrarActivity;
import pt.ubi.pdm.maoamiga.util.Tema;
import pt.ubi.pdm.maoamiga.util.UtilInterface;

import com.google.android.material.snackbar.Snackbar;

import java.util.ArrayList;
import java.util.List;

/**
 * Ecrã principal do cuidador: as pessoas que acompanha. Tocar numa abre o dia dela;
 * o botão "Ligar a um paciente" pede o código que o paciente vê no Perfil.
 */
public class CuidadorActivity extends AppCompatActivity {

    private ActivityCuidadorBinding binding;
    private CuidadorViewModel viewModel;

    private final ActivityResultLauncher<String> pedirPermissaoNotificacoes =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), concedida -> {
                if (!concedida) {
                    Snackbar.make(binding.getRoot(), R.string.aviso_cuidador_sem_notificacoes, Snackbar.LENGTH_LONG).show();
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (ContaCuidador.uidCuidador() == null) {
            // Sessão terminada (ex.: palavra-passe alterada noutro sítio): volta ao arranque
            abrirArranque();
            return;
        }
        EdgeToEdge.enable(this);
        binding = ActivityCuidadorBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        UtilInterface.aplicarInsets(binding.getRoot());
        setSupportActionBar(binding.toolbar);
        setTitle("");
        binding.textoSubtitulo.setText(getString(R.string.cuidador_subtitulo, ContaCuidador.nomeCuidador()));

        PessoaAdapter adapter = new PessoaAdapter(
                pessoa -> startActivity(PacienteActivity.criarIntent(this, pessoa.id, pessoa.nome)),
                this::confirmarDeixarDeAcompanhar);
        binding.lista.setLayoutManager(new LinearLayoutManager(this));
        binding.lista.setAdapter(adapter);
        binding.botaoAdicionar.setOnClickListener(v -> startActivity(new Intent(this, LigarPacienteActivity.class)));

        viewModel = new ViewModelProvider(this).get(CuidadorViewModel.class);
        viewModel.getPacientes().observe(this, pacientes -> {
            List<PessoaAdapter.Pessoa> pessoas = new ArrayList<>();
            for (CuidadorRepository.Paciente paciente : pacientes) {
                pessoas.add(new PessoaAdapter.Pessoa(paciente.id, paciente.nome));
            }
            adapter.submitList(pessoas);
            binding.lista.setVisibility(pessoas.isEmpty() ? View.GONE : View.VISIBLE);
            binding.textoVazio.setVisibility(pessoas.isEmpty() ? View.VISIBLE : View.GONE);
        });

        if (savedInstanceState == null) {
            Trabalhos.agendar(this);
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !Notificacoes.podeNotificar(this)) {
                pedirPermissaoNotificacoes.launch(Manifest.permission.POST_NOTIFICATIONS);
            }
        }
    }

    private void confirmarDeixarDeAcompanhar(PessoaAdapter.Pessoa pessoa) {
        UtilInterface.confirmar(this, R.string.deixar_de_acompanhar,
                getString(R.string.deixar_de_acompanhar_mensagem, pessoa.nome), R.string.deixar_de_acompanhar,
                () -> viewModel.deixarDeAcompanhar(pessoa.id));
    }

    private void confirmarTerminarSessao() {
        UtilInterface.confirmar(this, R.string.terminar_sessao, getString(R.string.terminar_sessao_cuidador_mensagem),
                R.string.terminar_sessao, () -> {
                    new ContaCuidador(this).sair();
                    abrirArranque();
                });
    }

    private void abrirArranque() {
        startActivity(new Intent(this, EntrarActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK));
        finish();
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_cuidador, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == R.id.acao_terminar_sessao) {
            confirmarTerminarSessao();
            return true;
        }
        if (item.getItemId() == R.id.acao_aparencia) {
            Tema.escolher(this);
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
}
