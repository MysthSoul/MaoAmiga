package pt.ubi.pdm.maoamiga.ui.comum;

import android.Manifest;
import android.content.Context;

import androidx.activity.result.ActivityResultCaller;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;

import pt.ubi.pdm.maoamiga.R;
import pt.ubi.pdm.maoamiga.alarmes.Agendador;
import pt.ubi.pdm.maoamiga.localizacao.PermissoesLocalizacao;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

/**
 * Pede as autorizações de localização pela ordem que o Android exige:
 * primeiro a localização precisa e, só depois, "Permitir sempre" (segundo plano),
 * com uma explicação antes, porque essa escolha é feita numa página das definições.
 * <p>
 * Tem de ser criado quando a Activity/Fragment é criada (regra do registerForActivityResult).
 */
public class PedidoLocalizacao {

    private final ActivityResultLauncher<String[]> pedirPrecisa;
    private final ActivityResultLauncher<String> pedirSegundoPlano;
    private final Runnable aoMudar;

    private Context contexto;
    private boolean querSegundoPlano;

    public PedidoLocalizacao(ActivityResultCaller origem, Runnable aoMudar) {
        this.aoMudar = aoMudar;
        pedirPrecisa = origem.registerForActivityResult(
                new ActivityResultContracts.RequestMultiplePermissions(), resultado -> {
                    if (contexto != null && querSegundoPlano && PermissoesLocalizacao.temPrecisa(contexto)
                            && !PermissoesLocalizacao.temSegundoPlano(contexto)) {
                        explicarSegundoPlano();
                    } else {
                        concluir();
                    }
                });
        pedirSegundoPlano = origem.registerForActivityResult(
                new ActivityResultContracts.RequestPermission(), concedida -> concluir());
    }

    /**
     * @param segundoPlano true para os avisos por local (funcionam com a app fechada);
     *                     false quando só é preciso saber a posição agora
     */
    public void pedir(Context context, boolean segundoPlano) {
        contexto = context;
        querSegundoPlano = segundoPlano;
        if (!PermissoesLocalizacao.temPrecisa(context)) {
            pedirPrecisa.launch(new String[]{
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION});
        } else if (segundoPlano && !PermissoesLocalizacao.temSegundoPlano(context)) {
            explicarSegundoPlano();
        } else {
            concluir();
        }
    }

    private void explicarSegundoPlano() {
        new MaterialAlertDialogBuilder(contexto)
                .setTitle(R.string.localizacao_sempre_titulo)
                .setMessage(R.string.localizacao_sempre_mensagem)
                .setNegativeButton(R.string.agora_nao, (d, b) -> concluir())
                .setPositiveButton(R.string.continuar, (d, b) ->
                        pedirSegundoPlano.launch(Manifest.permission.ACCESS_BACKGROUND_LOCATION))
                .show();
    }

    private void concluir() {
        if (contexto != null && PermissoesLocalizacao.temTodas(contexto)) {
            // As zonas de aviso que ficaram por registar sem autorização são registadas agora
            Agendador.reagendarTodosEmSegundoPlano(contexto);
        }
        aoMudar.run();
    }
}
