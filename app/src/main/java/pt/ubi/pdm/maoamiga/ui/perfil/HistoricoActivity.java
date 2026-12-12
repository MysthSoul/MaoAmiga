package pt.ubi.pdm.maoamiga.ui.perfil;

import android.os.Bundle;
import android.view.View;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;

import pt.ubi.pdm.maoamiga.R;
import pt.ubi.pdm.maoamiga.databinding.ActivityHistoricoBinding;
import pt.ubi.pdm.maoamiga.util.UtilInterface;

/**
 * Histórico das respostas aos lembretes ("Já tomei" e "Adiar"), do mais recente para o mais antigo.
 */
public class HistoricoActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        ActivityHistoricoBinding binding = ActivityHistoricoBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        UtilInterface.aplicarInsets(binding.getRoot());

        setSupportActionBar(binding.toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }
        setTitle(R.string.titulo_historico);

        RegistoAdapter adapter = new RegistoAdapter();
        binding.lista.setLayoutManager(new LinearLayoutManager(this));
        binding.lista.setAdapter(adapter);

        new ViewModelProvider(this).get(HistoricoViewModel.class).getHistorico().observe(this, registos -> {
            adapter.submitList(registos);
            binding.textoVazio.setVisibility(registos.isEmpty() ? View.VISIBLE : View.GONE);
        });
    }

    @Override
    public boolean onSupportNavigateUp() {
        getOnBackPressedDispatcher().onBackPressed();
        return true;
    }
}
