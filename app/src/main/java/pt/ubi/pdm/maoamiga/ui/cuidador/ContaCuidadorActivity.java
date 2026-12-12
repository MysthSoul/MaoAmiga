package pt.ubi.pdm.maoamiga.ui.cuidador;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.view.inputmethod.EditorInfo;

import androidx.activity.EdgeToEdge;
import androidx.annotation.StringRes;
import androidx.appcompat.app.AppCompatActivity;

import pt.ubi.pdm.maoamiga.R;
import pt.ubi.pdm.maoamiga.databinding.ActivityContaCuidadorBinding;
import pt.ubi.pdm.maoamiga.remoto.ContaCuidador;
import pt.ubi.pdm.maoamiga.util.UtilInterface;
import pt.ubi.pdm.maoamiga.util.Validacao;

import com.google.android.material.snackbar.Snackbar;

/**
 * Cuidador: entrar com uma conta existente ou criar uma nova. Ao contrário do paciente, o cuidador
 * precisa de uma conta "a sério" (email) para continuar a acompanhar se mudar de telemóvel.
 */
public class ContaCuidadorActivity extends AppCompatActivity {

    private ActivityContaCuidadorBinding binding;
    private ContaCuidador conta;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        binding = ActivityContaCuidadorBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        UtilInterface.aplicarInsets(binding.getRoot());

        setSupportActionBar(binding.toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }
        setTitle(R.string.titulo_conta_cuidador);
        conta = new ContaCuidador(this);

        UtilInterface.limparErroAoEscrever(binding.campoNome);
        UtilInterface.limparErroAoEscrever(binding.campoEmail);
        UtilInterface.limparErroAoEscrever(binding.campoPalavraPasse);
        binding.grupoModo.addOnButtonCheckedListener((grupo, id, marcado) -> atualizarModo());
        binding.botaoContinuar.setOnClickListener(v -> continuar());
        binding.botaoEsqueci.setOnClickListener(v -> recuperarPalavraPasse());
        if (binding.campoPalavraPasse.getEditText() != null) {
            binding.campoPalavraPasse.getEditText().setOnEditorActionListener((vista, acao, evento) -> {
                if (acao == EditorInfo.IME_ACTION_DONE) {
                    continuar();
                    return true;
                }
                return false;
            });
        }
        atualizarModo();
    }

    private boolean criarConta() {
        return binding.grupoModo.getCheckedButtonId() == R.id.botao_modo_criar;
    }

    private void atualizarModo() {
        boolean criar = criarConta();
        binding.campoNome.setVisibility(criar ? View.VISIBLE : View.GONE);
        binding.botaoEsqueci.setVisibility(criar ? View.GONE : View.VISIBLE);
        binding.botaoContinuar.setText(criar ? R.string.criar_conta : R.string.entrar);
    }

    private void continuar() {
        String nome = UtilInterface.lerTexto(binding.campoNome);
        String email = UtilInterface.lerTexto(binding.campoEmail);
        // A palavra-passe não é aparada: espaços podem fazer parte dela
        String palavraPasse = binding.campoPalavraPasse.getEditText() == null ? ""
                : String.valueOf(binding.campoPalavraPasse.getEditText().getText());

        boolean criar = criarConta();
        boolean temErros = criar && UtilInterface.mostrarErro(binding.campoNome, Validacao.validarNomePessoa(nome));
        temErros |= UtilInterface.mostrarErro(binding.campoEmail, Validacao.validarEmail(email));
        temErros |= UtilInterface.mostrarErro(binding.campoPalavraPasse, Validacao.validarPalavraPasse(palavraPasse));
        if (temErros) {
            return;
        }
        aTrabalhar(true);
        if (criar) {
            conta.criarConta(nome, email, palavraPasse, this::concluir);
        } else {
            conta.entrar(email, palavraPasse, this::concluir);
        }
    }

    private void concluir(@StringRes int erro) {
        aTrabalhar(false);
        if (erro != 0) {
            Snackbar.make(binding.getRoot(), erro, Snackbar.LENGTH_LONG).show();
            return;
        }
        startActivity(new Intent(this, CuidadorActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK));
        finish();
    }

    private void recuperarPalavraPasse() {
        String email = UtilInterface.lerTexto(binding.campoEmail);
        if (UtilInterface.mostrarErro(binding.campoEmail, Validacao.validarEmail(email))) {
            return;
        }
        aTrabalhar(true);
        conta.recuperarPalavraPasse(email, erro -> {
            aTrabalhar(false);
            Snackbar.make(binding.getRoot(), erro == 0 ? R.string.email_recuperacao_enviado : erro,
                    Snackbar.LENGTH_LONG).show();
        });
    }

    private void aTrabalhar(boolean sim) {
        binding.progresso.setVisibility(sim ? View.VISIBLE : View.GONE);
        binding.botaoContinuar.setEnabled(!sim);
        binding.botaoEsqueci.setEnabled(!sim);
    }

    @Override
    public boolean onSupportNavigateUp() {
        getOnBackPressedDispatcher().onBackPressed();
        return true;
    }
}
