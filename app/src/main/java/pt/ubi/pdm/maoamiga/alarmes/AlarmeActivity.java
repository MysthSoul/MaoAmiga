package pt.ubi.pdm.maoamiga.alarmes;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.speech.tts.TextToSpeech;
import android.text.TextUtils;
import android.view.View;
import android.view.WindowManager;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import pt.ubi.pdm.maoamiga.R;
import pt.ubi.pdm.maoamiga.data.entity.Lembrete;
import pt.ubi.pdm.maoamiga.data.entity.Registo;
import pt.ubi.pdm.maoamiga.data.repository.RegistoRepository;
import pt.ubi.pdm.maoamiga.databinding.ActivityAlarmeBinding;
import pt.ubi.pdm.maoamiga.util.FormatoLembrete;

import java.util.Locale;

/**
 * Ecrã de alarme em ecrã inteiro, como o despertador do telemóvel.
 * Aparece por cima do ecrã de bloqueio e não pede o PIN, para responder depressa.
 */
public class AlarmeActivity extends AppCompatActivity {

    private static final String EXTRA_TITULO = "pt.ubi.pdm.maoamiga.EXTRA_TITULO";
    private static final String EXTRA_DESCRICAO = "pt.ubi.pdm.maoamiga.EXTRA_DESCRICAO";
    private static final String EXTRA_CATEGORIA = "pt.ubi.pdm.maoamiga.EXTRA_CATEGORIA";
    private static final String EXTRA_CRIADO_POR = "pt.ubi.pdm.maoamiga.EXTRA_CRIADO_POR";

    public static Intent criarIntent(Context context, Lembrete lembrete, long previsto) {
        return new Intent(context, AlarmeActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_NO_USER_ACTION)
                .putExtra(GestorAlarmes.EXTRA_LEMBRETE_ID, lembrete.id)
                .putExtra(GestorAlarmes.EXTRA_PREVISTO, previsto)
                .putExtra(EXTRA_TITULO, lembrete.titulo)
                .putExtra(EXTRA_DESCRICAO, lembrete.descricao)
                .putExtra(EXTRA_CATEGORIA, lembrete.categoria)
                .putExtra(EXTRA_CRIADO_POR, lembrete.criadoPor);
    }

    private long lembreteId;
    private long previsto;
    private TextToSpeech voz;
    private ActivityAlarmeBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setShowWhenLocked(true);
        setTurnScreenOn(true);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        binding = ActivityAlarmeBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        Intent intent = getIntent();
        lembreteId = intent.getLongExtra(GestorAlarmes.EXTRA_LEMBRETE_ID, -1);
        previsto = intent.getLongExtra(GestorAlarmes.EXTRA_PREVISTO, System.currentTimeMillis());
        if (lembreteId < 0) {
            finish();
            return;
        }

        String titulo = intent.getStringExtra(EXTRA_TITULO);
        String descricao = intent.getStringExtra(EXTRA_DESCRICAO);
        String autor = intent.getStringExtra(EXTRA_CRIADO_POR);
        int categoria = intent.getIntExtra(EXTRA_CATEGORIA, Lembrete.CATEGORIA_OUTRO);

        binding.textoHora.setText(FormatoLembrete.formatarHora(this, previsto));
        binding.textoData.setText(FormatoLembrete.formatarDataLonga(previsto));
        binding.textoTitulo.setText(titulo);
        mostrarSeExistir(binding.textoDescricao, descricao, descricao);
        mostrarSeExistir(binding.textoCriadoPor, autor, getString(R.string.alarme_criado_por, autor));

        binding.textoAdiar.setText(getString(R.string.acao_adiar, GestorAlarmes.MINUTOS_ADIAR));
        binding.textoFeito.setText(FormatoLembrete.rotuloFeito(this, categoria));
        binding.botaoFeito.setContentDescription(binding.textoFeito.getText());
        binding.botaoFeito.setOnClickListener(v -> responder(Registo.ESTADO_FEITO));
        binding.botaoAdiar.setOnClickListener(v -> responder(Registo.ESTADO_ADIADO));

        prepararLeituraEmVozAlta(titulo, descricao);
    }

    private void mostrarSeExistir(TextView vista, String valor, String texto) {
        vista.setText(texto);
        vista.setVisibility(TextUtils.isEmpty(valor) ? View.GONE : View.VISIBLE);
    }

    /** O botão só fica visível se o telemóvel tiver voz em português. */
    private void prepararLeituraEmVozAlta(String titulo, String descricao) {
        binding.botaoLerVoz.setVisibility(View.GONE);
        voz = new TextToSpeech(this, estado -> {
            if (estado != TextToSpeech.SUCCESS || voz == null) {
                return;
            }
            int idioma = voz.setLanguage(new Locale("pt", "PT"));
            if (idioma == TextToSpeech.LANG_MISSING_DATA || idioma == TextToSpeech.LANG_NOT_SUPPORTED) {
                return;
            }
            String frase = TextUtils.isEmpty(descricao) ? titulo : titulo + ". " + descricao;
            binding.botaoLerVoz.setVisibility(View.VISIBLE);
            binding.botaoLerVoz.setOnClickListener(v ->
                    voz.speak(frase, TextToSpeech.QUEUE_FLUSH, null, "alarme"));
        });
    }

    private void responder(int estado) {
        new RegistoRepository(this).responder(lembreteId, previsto, estado);
        finish();
    }

    @Override
    protected void onDestroy() {
        if (voz != null) {
            voz.stop();
            voz.shutdown();
            voz = null;
        }
        super.onDestroy();
    }
}
