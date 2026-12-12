package pt.ubi.pdm.maoamiga.ui.perfil;

import android.graphics.Bitmap;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;

import pt.ubi.pdm.maoamiga.R;
import pt.ubi.pdm.maoamiga.databinding.ActivityLigarCuidadorBinding;
import pt.ubi.pdm.maoamiga.remoto.LigacaoPaciente;
import pt.ubi.pdm.maoamiga.ui.comum.Qr;
import pt.ubi.pdm.maoamiga.util.FormatoLembrete;
import pt.ubi.pdm.maoamiga.util.UtilInterface;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

/**
 * Paciente: mostra um código de 6 algarismos e o QR correspondente. Quando um cuidador o escreve,
 * pergunta se o aceita; só depois de aceitar o cuidador passa a ver os lembretes.
 */
public class LigarCuidadorActivity extends AppCompatActivity {

    private ActivityLigarCuidadorBinding binding;
    private LigarCuidadorViewModel viewModel;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        binding = ActivityLigarCuidadorBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        UtilInterface.aplicarInsets(binding.getRoot());

        setSupportActionBar(binding.toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }
        setTitle(R.string.titulo_ligar_cuidador);

        viewModel = new ViewModelProvider(this).get(LigarCuidadorViewModel.class);
        binding.botaoTentarDeNovo.setOnClickListener(v -> viewModel.criarCodigo());
        viewModel.getEstado().observe(this, this::mostrarEstado);
        viewModel.getCodigo().observe(this, this::mostrarCodigo);
        viewModel.getPedido().observe(this, this::perguntarSeAceita);
    }

    private void mostrarEstado(LigarCuidadorViewModel.Estado estado) {
        binding.progresso.setVisibility(estado == LigarCuidadorViewModel.Estado.A_CRIAR ? View.VISIBLE : View.GONE);
        binding.painelErro.setVisibility(estado == LigarCuidadorViewModel.Estado.SEM_INTERNET ? View.VISIBLE : View.GONE);
        binding.painelCodigo.setVisibility(estado == LigarCuidadorViewModel.Estado.A_ESPERA ? View.VISIBLE : View.GONE);
        if (estado == LigarCuidadorViewModel.Estado.LIGADO) {
            Toast.makeText(this, R.string.cuidador_ligado, Toast.LENGTH_LONG).show();
            finish();
        }
    }

    private void mostrarCodigo(String codigo) {
        if (codigo == null) {
            return;
        }
        // "482913" → "482 913": mais fácil de ler em voz alta
        binding.textoCodigo.setText(getString(R.string.formato_codigo, codigo.substring(0, 3), codigo.substring(3)));
        binding.textoValidade.setText(getString(R.string.codigo_valido_ate,
                FormatoLembrete.formatarHora(this, viewModel.getExpiraEm())));
        Bitmap qr = Qr.gerar(codigo, getResources().getDimensionPixelSize(R.dimen.tamanho_qr));
        binding.imagemQr.setImageBitmap(qr);
        binding.imagemQr.setVisibility(qr == null ? View.GONE : View.VISIBLE);
    }

    private void perguntarSeAceita(LigacaoPaciente.Pedido pedido) {
        if (pedido == null) {
            return;
        }
        new MaterialAlertDialogBuilder(this)
                .setTitle(getString(R.string.pedido_cuidador_titulo, pedido.nomeCuidador))
                .setMessage(R.string.pedido_cuidador_mensagem)
                .setCancelable(false)
                .setNegativeButton(R.string.recusar, (d, b) -> viewModel.recusar(pedido))
                .setPositiveButton(R.string.aceitar, (d, b) -> viewModel.aceitar(pedido))
                .show();
    }

    @Override
    public boolean onSupportNavigateUp() {
        getOnBackPressedDispatcher().onBackPressed();
        return true;
    }
}
