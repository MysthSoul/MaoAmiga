package pt.ubi.pdm.maoamiga.ui.entrada;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.view.inputmethod.EditorInfo;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;

import pt.ubi.pdm.maoamiga.R;
import pt.ubi.pdm.maoamiga.data.repository.DadosRepository;
import pt.ubi.pdm.maoamiga.data.repository.PerfilRepository;
import pt.ubi.pdm.maoamiga.databinding.ActivityEntrarBinding;
import pt.ubi.pdm.maoamiga.remoto.ContaCuidador;
import pt.ubi.pdm.maoamiga.remoto.Papel;
import pt.ubi.pdm.maoamiga.ui.PrincipalActivity;
import pt.ubi.pdm.maoamiga.ui.comum.Biometria;
import pt.ubi.pdm.maoamiga.ui.cuidador.ContaCuidadorActivity;
import pt.ubi.pdm.maoamiga.ui.cuidador.CuidadorActivity;
import pt.ubi.pdm.maoamiga.util.Sessao;
import pt.ubi.pdm.maoamiga.util.UtilInterface;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

/**
 * Ecrã de arranque da app. Na primeira vez pergunta para quem é a app (BoasVindasActivity);
 * o cuidador segue para a sua conta; o paciente entra com o PIN de 4 algarismos ou a impressão digital.
 */
public class EntrarActivity extends AppCompatActivity {

    private ActivityEntrarBinding binding;
    private EntrarViewModel viewModel;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        // O mesmo ecrã de arranque serve os dois papéis: cada um segue para o seu lado da app
        Papel.Tipo papel = Papel.obter(this);
        if (papel == Papel.Tipo.NENHUM) {
            abrir(BoasVindasActivity.class);
            return;
        }
        if (papel == Papel.Tipo.CUIDADOR) {
            abrir(ContaCuidador.uidCuidador() != null ? CuidadorActivity.class : ContaCuidadorActivity.class);
            return;
        }
        if (Sessao.isAtiva()) {
            abrir(PrincipalActivity.class);
            return;
        }
        EdgeToEdge.enable(this);
        binding = ActivityEntrarBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        UtilInterface.aplicarInsets(binding.getRoot());

        viewModel = new ViewModelProvider(this).get(EntrarViewModel.class);
        binding.textoOla.setText(getString(R.string.entrar_ola, viewModel.getNome()));

        UtilInterface.limparErroAoEscrever(binding.campoPin);
        binding.botaoEntrar.setOnClickListener(v -> entrarComPin());
        if (binding.campoPin.getEditText() != null) {
            binding.campoPin.getEditText().setOnEditorActionListener((vista, acao, evento) -> {
                if (acao == EditorInfo.IME_ACTION_DONE) {
                    entrarComPin();
                    return true;
                }
                return false;
            });
        }
        binding.botaoEsqueci.setOnClickListener(v -> esqueciPin());

        viewModel.getAVerificar().observe(this, aVerificar -> binding.botaoEntrar.setEnabled(!aVerificar));
        viewModel.getResultado().observe(this, this::mostrarResultado);

        boolean podeUsarBiometria = viewModel.isBiometriaAtiva() && Biometria.disponivel(this);
        if (podeUsarBiometria) {
            binding.botaoBiometria.setVisibility(View.VISIBLE);
            binding.botaoBiometria.setOnClickListener(v -> entrarComBiometria());
            if (viewModel.deveMostrarBiometriaAutomaticamente()) {
                entrarComBiometria();
            }
        }
    }

    private void entrarComPin() {
        String pin = UtilInterface.lerTexto(binding.campoPin);
        if (pin.isEmpty()) {
            binding.campoPin.setError(getString(R.string.erro_pin_obrigatorio));
            return;
        }
        viewModel.verificar(pin);
    }

    private void entrarComBiometria() {
        Biometria.autenticar(this, () -> {
            viewModel.registarEntradaBiometrica();
            entrar();
        });
    }

    private void mostrarResultado(PerfilRepository.ResultadoPin resultado) {
        if (resultado == null) {
            return;
        }
        if (resultado.correto) {
            entrar();
        } else if (resultado.segundosBloqueado > 0) {
            binding.campoPin.setError(getString(R.string.erro_pin_bloqueado, resultado.segundosBloqueado));
        } else {
            binding.campoPin.setError(getResources().getQuantityString(R.plurals.erro_pin_errado,
                    resultado.tentativasRestantes, resultado.tentativasRestantes));
        }
    }

    /**
     * Sem servidor não há recuperação por email: com impressão digital define-se um PIN novo;
     * sem ela, a única saída é recomeçar (com confirmação, porque apaga tudo).
     */
    private void esqueciPin() {
        if (viewModel.isBiometriaAtiva() && Biometria.disponivel(this)) {
            new MaterialAlertDialogBuilder(this)
                    .setTitle(R.string.esqueci_pin)
                    .setMessage(R.string.esqueci_pin_com_biometria)
                    .setNegativeButton(R.string.cancelar, null)
                    .setPositiveButton(R.string.continuar, (d, b) -> Biometria.autenticar(this, () -> {
                        viewModel.registarEntradaBiometrica();
                        Sessao.iniciar();
                        startActivity(CriarPerfilActivity.criarIntentAlterarPin(this, true));
                        finish();
                    }))
                    .show();
        } else {
            UtilInterface.confirmar(this, R.string.esqueci_pin, getString(R.string.esqueci_pin_sem_biometria),
                    R.string.apagar_e_recomecar,
                    () -> new DadosRepository(this).apagarTudo(() -> abrir(BoasVindasActivity.class)));
        }
    }

    private void entrar() {
        Sessao.iniciar();
        abrir(PrincipalActivity.class);
    }

    private void abrir(Class<?> destino) {
        startActivity(new Intent(this, destino).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK));
        finish();
    }
}
