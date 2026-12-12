package pt.ubi.pdm.maoamiga.ui.cuidador;

import android.os.Bundle;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.annotation.StringRes;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;

import pt.ubi.pdm.maoamiga.R;
import pt.ubi.pdm.maoamiga.databinding.ActivityLigarPacienteBinding;
import pt.ubi.pdm.maoamiga.ui.comum.Qr;
import pt.ubi.pdm.maoamiga.util.UtilInterface;
import pt.ubi.pdm.maoamiga.util.Validacao;

import com.google.android.material.snackbar.Snackbar;
import com.google.mlkit.vision.barcode.common.Barcode;
import com.google.mlkit.vision.codescanner.GmsBarcodeScannerOptions;
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning;

/**
 * Cuidador: ligar-se a um paciente com o código de 6 algarismos, escrito ou lido do QR.
 * O leitor de QR é o do Google Play Services: abre a câmara num ecrã próprio, por isso a app
 * não precisa de pedir autorização para usar a câmara.
 */
public class LigarPacienteActivity extends AppCompatActivity {

    private ActivityLigarPacienteBinding binding;
    private LigarPacienteViewModel viewModel;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        binding = ActivityLigarPacienteBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        UtilInterface.aplicarInsets(binding.getRoot());

        setSupportActionBar(binding.toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }
        setTitle(R.string.ligar_paciente);

        UtilInterface.limparErroAoEscrever(binding.campoCodigo);
        binding.botaoLigar.setOnClickListener(v -> ligar(UtilInterface.lerTexto(binding.campoCodigo)));
        binding.botaoLerQr.setOnClickListener(v -> lerQr());
        if (binding.campoCodigo.getEditText() != null) {
            binding.campoCodigo.getEditText().setOnEditorActionListener((vista, acao, evento) -> {
                if (acao == EditorInfo.IME_ACTION_DONE) {
                    ligar(UtilInterface.lerTexto(binding.campoCodigo));
                    return true;
                }
                return false;
            });
        }

        viewModel = new ViewModelProvider(this).get(LigarPacienteViewModel.class);
        viewModel.getEstado().observe(this, this::mostrarEstado);
    }

    private void ligar(String texto) {
        if (UtilInterface.mostrarErro(binding.campoCodigo, Validacao.validarCodigoLigacao(texto))) {
            return;
        }
        viewModel.ligar(Validacao.limparCodigo(texto));
    }

    private void lerQr() {
        GmsBarcodeScannerOptions opcoes = new GmsBarcodeScannerOptions.Builder()
                .setBarcodeFormats(Barcode.FORMAT_QR_CODE)
                .build();
        GmsBarcodeScanning.getClient(this, opcoes).startScan()
                .addOnSuccessListener(qr -> {
                    String codigo = Qr.lerCodigo(qr.getRawValue());
                    if (codigo == null) {
                        Snackbar.make(binding.getRoot(), R.string.erro_qr_desconhecido, Snackbar.LENGTH_LONG).show();
                        return;
                    }
                    if (binding.campoCodigo.getEditText() != null) {
                        binding.campoCodigo.getEditText().setText(codigo);
                    }
                    ligar(codigo);
                })
                // Cancelar a leitura não é um erro; uma falha real (ex.: leitor por instalar) é
                .addOnFailureListener(e ->
                        Snackbar.make(binding.getRoot(), R.string.erro_ler_qr, Snackbar.LENGTH_LONG).show());
    }

    private void mostrarEstado(LigarPacienteViewModel.Estado estado) {
        boolean aTrabalhar = estado == LigarPacienteViewModel.Estado.A_ENVIAR
                || estado == LigarPacienteViewModel.Estado.A_ESPERA;
        binding.painelEspera.setVisibility(estado == LigarPacienteViewModel.Estado.A_ESPERA ? View.VISIBLE : View.GONE);
        binding.botaoLigar.setEnabled(!aTrabalhar);
        binding.botaoLerQr.setEnabled(!aTrabalhar);
        switch (estado) {
            case ACEITE:
                Toast.makeText(this, R.string.paciente_ligado, Toast.LENGTH_LONG).show();
                finish();
                break;
            case RECUSADO:
                mostrarErro(R.string.erro_pedido_recusado);
                break;
            case CANCELADO:
                mostrarErro(R.string.erro_pedido_cancelado);
                break;
            case NAO_EXISTE:
                mostrarErro(R.string.erro_codigo_nao_existe);
                break;
            case EXPIRADO:
                mostrarErro(R.string.erro_codigo_expirado);
                break;
            case SEM_INTERNET:
                mostrarErro(R.string.erro_sem_internet);
                break;
            default:
                break;
        }
    }

    private void mostrarErro(@StringRes int mensagem) {
        binding.campoCodigo.setError(getString(mensagem));
    }

    @Override
    public boolean onSupportNavigateUp() {
        getOnBackPressedDispatcher().onBackPressed();
        return true;
    }
}
