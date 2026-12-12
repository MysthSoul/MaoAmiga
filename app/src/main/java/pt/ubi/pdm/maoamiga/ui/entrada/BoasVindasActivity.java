package pt.ubi.pdm.maoamiga.ui.entrada;

import android.content.Intent;
import android.os.Bundle;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;

import pt.ubi.pdm.maoamiga.databinding.ActivityBoasVindasBinding;
import pt.ubi.pdm.maoamiga.ui.cuidador.ContaCuidadorActivity;
import pt.ubi.pdm.maoamiga.util.UtilInterface;

/**
 * Primeira utilização: escolher se a app é para a própria pessoa (perfil local com PIN)
 * ou para acompanhar alguém (conta de cuidador com email).
 */
public class BoasVindasActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        ActivityBoasVindasBinding binding = ActivityBoasVindasBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        UtilInterface.aplicarInsets(binding.getRoot());

        // Sem CLEAR_TASK: "voltar" no ecrã seguinte regressa aqui para escolher a outra opção
        binding.cartaoParaMim.setOnClickListener(v -> startActivity(new Intent(this, CriarPerfilActivity.class)));
        binding.cartaoCuidador.setOnClickListener(v -> startActivity(new Intent(this, ContaCuidadorActivity.class)));
    }
}
