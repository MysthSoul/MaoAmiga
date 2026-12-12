package pt.ubi.pdm.maoamiga.ui;

import android.Manifest;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;

import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.IdRes;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;

import pt.ubi.pdm.maoamiga.R;
import pt.ubi.pdm.maoamiga.alarmes.Agendador;
import pt.ubi.pdm.maoamiga.alarmes.GestorAlarmes;
import pt.ubi.pdm.maoamiga.alarmes.Notificacoes;
import pt.ubi.pdm.maoamiga.data.repository.PerfilRepository;
import pt.ubi.pdm.maoamiga.databinding.ActivityPrincipalBinding;
import pt.ubi.pdm.maoamiga.remoto.SincronizacaoPaciente;
import pt.ubi.pdm.maoamiga.remoto.Trabalhos;
import pt.ubi.pdm.maoamiga.ui.entrada.EntrarActivity;
import pt.ubi.pdm.maoamiga.ui.inicio.InicioFragment;
import pt.ubi.pdm.maoamiga.ui.lembretes.LembretesFragment;
import pt.ubi.pdm.maoamiga.ui.lugares.LugaresFragment;
import pt.ubi.pdm.maoamiga.ui.perfil.PerfilFragment;
import pt.ubi.pdm.maoamiga.util.Sessao;
import pt.ubi.pdm.maoamiga.util.UtilInterface;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;
import com.google.firebase.firestore.ListenerRegistration;

/**
 * Ecrã principal, com a barra de navegação (Hoje, Lembretes, Lugares, Perfil).
 * Só abre depois de a pessoa entrar; caso contrário reencaminha para o ecrã certo.
 */
public class PrincipalActivity extends AppCompatActivity {

    private ActivityPrincipalBinding binding;
    /** Recebe em tempo real os lembretes alterados pelo cuidador enquanto a app está visível. */
    private ListenerRegistration ouvinteCuidador;

    private final ActivityResultLauncher<String> pedirPermissaoNotificacoes =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), concedida -> {
                if (!concedida) {
                    Snackbar.make(binding.getRoot(), R.string.aviso_sem_notificacoes, Snackbar.LENGTH_LONG).show();
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (reencaminharSeNecessario()) {
            return;
        }
        EdgeToEdge.enable(this);
        binding = ActivityPrincipalBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        UtilInterface.aplicarInsets(binding.getRoot());

        binding.navegacao.setOnItemSelectedListener(item -> {
            mostrar(criarFragmento(item.getItemId()));
            return true;
        });

        // Ao rodar o ecrã o Android repõe sozinho o fragmento que estava aberto
        if (savedInstanceState == null) {
            mostrar(new InicioFragment());
            pedirPermissoesEssenciais();
        }
        Trabalhos.agendar(this);
    }

    @Override
    protected void onStart() {
        super.onStart();
        if (binding != null) {
            ouvinteCuidador = SincronizacaoPaciente.ouvir(this);
            Agendador.verificarAoAbrir(this);
        }
    }

    @Override
    protected void onStop() {
        if (ouvinteCuidador != null) {
            ouvinteCuidador.remove();
            ouvinteCuidador = null;
        }
        super.onStop();
    }

    /** Sem perfil de paciente ou sem sessão: o EntrarActivity decide para onde ir. */
    private boolean reencaminharSeNecessario() {
        if (new PerfilRepository(this).existe() && Sessao.isAtiva()) {
            return false;
        }
        startActivity(new Intent(this, EntrarActivity.class));
        finish();
        return true;
    }

    /** Usado pelo ecrã Hoje para abrir o separador Lembretes. */
    public void abrirSeparador(@IdRes int itemMenu) {
        binding.navegacao.setSelectedItemId(itemMenu);
    }

    private Fragment criarFragmento(@IdRes int itemMenu) {
        if (itemMenu == R.id.nav_lembretes) {
            return new LembretesFragment();
        } else if (itemMenu == R.id.nav_lugares) {
            return new LugaresFragment();
        } else if (itemMenu == R.id.nav_perfil) {
            return new PerfilFragment();
        }
        return new InicioFragment();
    }

    private void mostrar(Fragment fragmento) {
        getSupportFragmentManager().beginTransaction()
                .replace(R.id.conteudo, fragmento)
                .commit();
    }

    /** Sem estas autorizações os lembretes não avisam; as de localização só se pedem quando são precisas. */
    private void pedirPermissoesEssenciais() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !Notificacoes.podeNotificar(this)) {
            pedirPermissaoNotificacoes.launch(Manifest.permission.POST_NOTIFICATIONS);
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !GestorAlarmes.podeAgendarExatos(this)) {
            new MaterialAlertDialogBuilder(this)
                    .setTitle(R.string.permissao_alarmes_titulo)
                    .setMessage(R.string.permissao_alarmes_mensagem)
                    .setNegativeButton(R.string.agora_nao, null)
                    .setPositiveButton(R.string.abrir_definicoes, (dialogo, botao) ->
                            startActivity(new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                                    Uri.parse("package:" + getPackageName()))))
                    .show();
        }
    }
}
