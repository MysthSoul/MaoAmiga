package pt.ubi.pdm.maoamiga.ui.entrada;

import android.content.Intent;
import android.os.Bundle;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;

import pt.ubi.pdm.maoamiga.databinding.ActivityBoasVindasBinding;
import pt.ubi.pdm.maoamiga.ui.cuidador.ContaCuidadorActivity;
import pt.ubi.pdm.maoamiga.util.UtilInterface;

/** Primeira utilização: a app é para a própria pessoa ou para acompanhar alguém? */
public class BoasVindasActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        ActivityBoasVindasBinding binding = ActivityBoasVindasBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        UtilInterface.aplicarInsets(binding.getRoot());

        // Sem CLEAR_TASK, para o "voltar" regressar aqui e dar para escolher a outra opção
        binding.cartaoParaMim.setOnClickListener(v -> startActivity(new Intent(this, CriarPerfilActivity.class)));
        binding.cartaoCuidador.setOnClickListener(v -> startActivity(new Intent(this, ContaCuidadorActivity.class)));
    }
}
