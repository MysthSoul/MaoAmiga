package pt.ubi.pdm.maoamiga.ui.entrada;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;

import pt.ubi.pdm.maoamiga.R;
import pt.ubi.pdm.maoamiga.data.repository.PerfilRepository;
import pt.ubi.pdm.maoamiga.databinding.ActivityCriarPerfilBinding;
import pt.ubi.pdm.maoamiga.ui.PrincipalActivity;
import pt.ubi.pdm.maoamiga.ui.comum.Biometria;
import pt.ubi.pdm.maoamiga.util.SegundoPlano;
import pt.ubi.pdm.maoamiga.util.Sessao;
import pt.ubi.pdm.maoamiga.util.UtilInterface;
import pt.ubi.pdm.maoamiga.util.Validacao;

/**
 * Criar o perfil local (nome + PIN) na primeira utilização, ou alterar o PIN.
 * O mesmo ecrã serve os dois casos para não duplicar a validação do PIN.
 */
public class CriarPerfilActivity extends AppCompatActivity {

    private static final String EXTRA_ALTERAR_PIN = "pt.ubi.pdm.maoamiga.EXTRA_ALTERAR_PIN";
    private static final String EXTRA_IR_PARA_INICIO = "pt.ubi.pdm.maoamiga.EXTRA_IR_PARA_INICIO";

    /** @param irParaInicio true quando se vem de "Esqueci-me do PIN" (no fim abre a app) */
    public static Intent criarIntentAlterarPin(Context context, boolean irParaInicio) {
        return new Intent(context, CriarPerfilActivity.class)
                .putExtra(EXTRA_ALTERAR_PIN, true)
                .putExtra(EXTRA_IR_PARA_INICIO, irParaInicio);
    }

    private ActivityCriarPerfilBinding binding;
    private PerfilRepository perfil;
    private boolean alterarPin;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        perfil = new PerfilRepository(this);
        alterarPin = getIntent().getBooleanExtra(EXTRA_ALTERAR_PIN, false);
        // Alterar o PIN só é possível depois de entrar
        if (alterarPin && (!Sessao.isAtiva() || !perfil.existe())) {
            finish();
            return;
        }

        EdgeToEdge.enable(this);
        binding = ActivityCriarPerfilBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        UtilInterface.aplicarInsets(binding.getRoot());

        if (alterarPin) {
            binding.textoTitulo.setText(R.string.titulo_alterar_pin);
            binding.textoExplicacao.setText(R.string.explicacao_alterar_pin);
            binding.campoNome.setVisibility(View.GONE);
            binding.interruptorBiometria.setVisibility(View.GONE);
            binding.botaoGuardar.setText(R.string.guardar_pin);
        } else {
            binding.textoTitulo.setText(R.string.titulo_criar_perfil);
            binding.textoExplicacao.setText(R.string.explicacao_criar_perfil);
            binding.botaoGuardar.setText(R.string.criar_perfil);
            boolean temBiometria = Biometria.disponivel(this);
            binding.interruptorBiometria.setVisibility(temBiometria ? View.VISIBLE : View.GONE);
            binding.interruptorBiometria.setChecked(temBiometria);
        }

        UtilInterface.limparErroAoEscrever(binding.campoNome);
        UtilInterface.limparErroAoEscrever(binding.campoPin);
        UtilInterface.limparErroAoEscrever(binding.campoConfirmarPin);
        binding.botaoGuardar.setOnClickListener(v -> guardar());
    }

    /** Valida todos os campos, mostra cada erro junto do campo e só guarda se estiver tudo certo. */
    private void guardar() {
        String nome = UtilInterface.lerTexto(binding.campoNome);
        String pin = UtilInterface.lerTexto(binding.campoPin);
        String confirmacao = UtilInterface.lerTexto(binding.campoConfirmarPin);

        boolean temErros = false;
        if (!alterarPin) {
            temErros = UtilInterface.mostrarErro(binding.campoNome, Validacao.validarNomePessoa(nome));
        }
        temErros |= UtilInterface.mostrarErro(binding.campoPin, Validacao.validarPin(pin));
        temErros |= UtilInterface.mostrarErro(binding.campoConfirmarPin, Validacao.validarConfirmacaoPin(pin, confirmacao));
        if (temErros) {
            return;
        }

        boolean biometria = binding.interruptorBiometria.getVisibility() == View.VISIBLE
                && binding.interruptorBiometria.isChecked();
        binding.botaoGuardar.setEnabled(false);
        SegundoPlano.executar(() -> {
            if (alterarPin) {
                perfil.alterarPin(pin);
            } else {
                perfil.criar(nome, pin, biometria);
            }
            return true;
        }, ok -> concluir());
    }

    private void concluir() {
        if (alterarPin) {
            Toast.makeText(this, R.string.pin_alterado, Toast.LENGTH_SHORT).show();
            if (!getIntent().getBooleanExtra(EXTRA_IR_PARA_INICIO, false)) {
                finish();
                return;
            }
        }
        Sessao.iniciar();
        startActivity(new Intent(this, PrincipalActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK));
        finish();
    }
}
