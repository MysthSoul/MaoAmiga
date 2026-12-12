package pt.ubi.pdm.maoamiga.ui.lugares;

import android.content.Context;
import android.content.Intent;
import android.location.Location;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.annotation.StringRes;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.Observer;
import androidx.lifecycle.ViewModelProvider;

import pt.ubi.pdm.maoamiga.R;
import pt.ubi.pdm.maoamiga.data.entity.Lugar;
import pt.ubi.pdm.maoamiga.databinding.ActivityEditarLugarBinding;
import pt.ubi.pdm.maoamiga.localizacao.LocalizacaoAtual;
import pt.ubi.pdm.maoamiga.localizacao.Moradas;
import pt.ubi.pdm.maoamiga.localizacao.PermissoesLocalizacao;
import pt.ubi.pdm.maoamiga.ui.comum.Mapa;
import pt.ubi.pdm.maoamiga.ui.comum.PedidoLocalizacao;
import pt.ubi.pdm.maoamiga.util.UtilInterface;
import pt.ubi.pdm.maoamiga.util.Validacao;

import com.google.android.material.snackbar.Snackbar;
import org.osmdroid.events.MapEventsReceiver;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.overlay.MapEventsOverlay;

/**
 * Criar (id = 0) ou editar um lugar. No modo "escolher" (criarIntentEscolher) serve o cuidador:
 * marca-se o sítio no mapa e o lugar é devolvido, sem ficar guardado neste telemóvel. O sítio escolhe-se de três formas, sem nunca escrever
 * coordenadas: procurar a rua (precisa de internet), tocar no mapa ou "Usar a minha localização
 * atual" (funciona sem internet). O mapa mostra o círculo da zona de aviso com o raio escolhido.
 */
public class EditarLugarActivity extends AppCompatActivity {

    private static final String EXTRA_ID = "pt.ubi.pdm.maoamiga.EXTRA_ID_LUGAR";
    private static final int RAIO_POR_DEFEITO = 150;

    public static Intent criarIntent(Context context, long id) {
        return new Intent(context, EditarLugarActivity.class).putExtra(EXTRA_ID, id);
    }

    // Modo "escolher" (usado pelo cuidador): não guarda na Room, devolve o lugar a quem abriu o ecrã
    private static final String EXTRA_ESCOLHER = "pt.ubi.pdm.maoamiga.EXTRA_ESCOLHER_LUGAR";
    private static final String RESULTADO_NOME = "nome";
    private static final String RESULTADO_LATITUDE = "latitude";
    private static final String RESULTADO_LONGITUDE = "longitude";
    private static final String RESULTADO_RAIO = "raio";
    private static final String RESULTADO_MORADA = "morada";

    public static Intent criarIntentEscolher(Context context) {
        return new Intent(context, EditarLugarActivity.class).putExtra(EXTRA_ESCOLHER, true);
    }

    /** Lê o lugar devolvido pelo modo "escolher" (ainda sem id, porque não está na Room). */
    public static Lugar lerResultado(Intent dados) {
        Lugar lugar = new Lugar();
        String nome = dados.getStringExtra(RESULTADO_NOME);
        lugar.nome = nome != null ? nome : "";
        lugar.latitude = dados.getDoubleExtra(RESULTADO_LATITUDE, 0);
        lugar.longitude = dados.getDoubleExtra(RESULTADO_LONGITUDE, 0);
        lugar.raioMetros = dados.getIntExtra(RESULTADO_RAIO, RAIO_POR_DEFEITO);
        lugar.morada = dados.getStringExtra(RESULTADO_MORADA);
        return lugar;
    }

    private ActivityEditarLugarBinding binding;
    private EditarLugarViewModel viewModel;
    private long idLugar;
    private boolean modoEscolher;
    private MapEventsOverlay toquesNoMapa;
    private final PedidoLocalizacao pedidoLocalizacao = new PedidoLocalizacao(this, this::usarLocalizacaoAtual);

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        binding = ActivityEditarLugarBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        UtilInterface.aplicarInsets(binding.getRoot());

        setSupportActionBar(binding.toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }
        idLugar = getIntent().getLongExtra(EXTRA_ID, 0);
        modoEscolher = getIntent().getBooleanExtra(EXTRA_ESCOLHER, false);
        setTitle(modoEscolher ? R.string.titulo_escolher_lugar
                : idLugar == 0 ? R.string.titulo_novo_lugar : R.string.titulo_editar_lugar);
        if (modoEscolher) {
            binding.botaoGuardar.setText(R.string.usar_este_lugar);
        }

        UtilInterface.limparErroAoEscrever(binding.campoNome);
        UtilInterface.limparErroAoEscrever(binding.campoRua);
        UtilInterface.limparErroAoEscrever(binding.campoRaio);
        binding.botaoGuardar.setOnClickListener(v -> guardar());
        binding.botaoLocalizacaoAtual.setOnClickListener(v -> pedidoLocalizacao.pedir(this, false));
        prepararPesquisa();

        viewModel = new ViewModelProvider(this).get(EditarLugarViewModel.class);
        prepararMapa();
        if (savedInstanceState == null && idLugar == 0) {
            escrever(binding.campoRaio.getEditText(), String.valueOf(RAIO_POR_DEFEITO));
        }
        if (idLugar != 0 && !viewModel.isCarregado()) {
            carregarLugar();
        } else if (viewModel.temSitio()) {
            // Ecrã rodado: o sítio já escolhido continua no ViewModel
            mostrarSitio(true);
        }
    }

    private void carregarLugar() {
        LiveData<Lugar> dados = viewModel.carregar(idLugar);
        dados.observe(this, new Observer<>() {
            @Override
            public void onChanged(Lugar lugar) {
                dados.removeObserver(this);
                if (lugar == null) {
                    Toast.makeText(EditarLugarActivity.this, R.string.erro_lugar_nao_encontrado,
                            Toast.LENGTH_LONG).show();
                    finish();
                    return;
                }
                viewModel.definirOriginal(lugar);
                escrever(binding.campoNome.getEditText(), lugar.nome);
                escrever(binding.campoRaio.getEditText(), String.valueOf(lugar.raioMetros));
                if (lugar.morada != null) {
                    viewModel.escolherSitio(lugar.latitude, lugar.longitude, lugar.morada);
                    mostrarSitio(true);
                } else {
                    escolherSitio(lugar.latitude, lugar.longitude, true);
                }
            }
        });
    }

    // ---------- As três formas de escolher o sítio ----------

    private void prepararPesquisa() {
        binding.campoRua.setEndIconOnClickListener(v -> procurarRua());
        EditText campo = binding.campoRua.getEditText();
        if (campo != null) {
            campo.setOnEditorActionListener((v, acao, evento) -> {
                if (acao == EditorInfo.IME_ACTION_SEARCH) {
                    procurarRua();
                    return true;
                }
                return false;
            });
        }
    }

    private void procurarRua() {
        String texto = UtilInterface.lerTexto(binding.campoRua);
        if (texto.isEmpty()) {
            binding.campoRua.setError(getString(R.string.erro_rua_vazia));
            return;
        }
        esconderTeclado();
        if (!Moradas.disponivel()) {
            binding.campoRua.setError(getString(R.string.erro_pesquisa_sem_internet));
            return;
        }
        mostrarProgresso(true);
        Moradas.procurar(this, texto, resultado -> {
            if (isFinishing() || isDestroyed()) {
                return;
            }
            mostrarProgresso(false);
            if (resultado == null) {
                // O Geocoder não distingue "sem internet" de "não existe", por isso a mensagem sugere as duas saídas
                binding.campoRua.setError(getString(R.string.erro_rua_nao_encontrada));
                return;
            }
            viewModel.escolherSitio(resultado.latitude, resultado.longitude, resultado.morada);
            mostrarSitio(true);
        });
    }

    private void prepararMapa() {
        Mapa.preparar(binding.mapa);
        toquesNoMapa = new MapEventsOverlay(new MapEventsReceiver() {
            @Override
            public boolean singleTapConfirmedHelper(GeoPoint ponto) {
                escolherSitio(ponto.getLatitude(), ponto.getLongitude(), false);
                return true;
            }

            @Override
            public boolean longPressHelper(GeoPoint ponto) {
                return false;
            }
        });
        binding.mapa.getOverlays().add(toquesNoMapa);
        // O círculo acompanha o raio enquanto se escreve
        UtilInterface.aoEscrever(binding.campoRaio, this::desenharSitio);
    }

    /** Chamado depois do pedido de autorização (concedida ou não). */
    private void usarLocalizacaoAtual() {
        if (!PermissoesLocalizacao.temPrecisa(this)) {
            Snackbar.make(binding.getRoot(), R.string.erro_sem_autorizacao_localizacao, Snackbar.LENGTH_LONG).show();
            return;
        }
        mostrarProgresso(true);
        LocalizacaoAtual.obter(this, this::receberLocalizacao);
    }

    private void receberLocalizacao(Location localizacao) {
        if (isFinishing() || isDestroyed()) {
            return;
        }
        mostrarProgresso(false);
        if (localizacao == null) {
            Snackbar.make(binding.getRoot(), R.string.erro_localizacao_indisponivel, Snackbar.LENGTH_LONG).show();
            return;
        }
        escolherSitio(localizacao.getLatitude(), localizacao.getLongitude(), true);
        Snackbar.make(binding.getRoot(), R.string.localizacao_obtida, Snackbar.LENGTH_SHORT).show();
    }

    // ---------- Mostrar o sítio escolhido ----------

    /** Guarda o ponto e vai buscar o nome da rua em segundo plano (se houver internet). */
    private void escolherSitio(double latitude, double longitude, boolean centrar) {
        viewModel.escolherSitio(latitude, longitude, null);
        mostrarSitio(centrar);
        binding.textoSitio.setText(R.string.a_procurar_morada);
        Moradas.nomeDaRua(this, latitude, longitude, morada -> {
            // Ignora respostas atrasadas se entretanto se escolheu outro sítio
            if (isFinishing() || isDestroyed() || !mesmoSitio(latitude, longitude)) {
                return;
            }
            viewModel.definirMorada(morada);
            mostrarMorada();
        });
    }

    private boolean mesmoSitio(double latitude, double longitude) {
        return viewModel.temSitio()
                && viewModel.getLatitude() == latitude
                && viewModel.getLongitude() == longitude;
    }

    /** @param centrar true para levar o mapa até ao sítio (pesquisa, GPS ou lugar carregado) */
    private void mostrarSitio(boolean centrar) {
        binding.campoRua.setError(null);
        desenharSitio();
        mostrarMorada();
        if (centrar && viewModel.temSitio()) {
            binding.mapa.getController().setZoom(Mapa.ZOOM_RUA);
            binding.mapa.getController().setCenter(new GeoPoint(viewModel.getLatitude(), viewModel.getLongitude()));
        }
    }

    private void mostrarMorada() {
        if (!viewModel.temSitio()) {
            binding.textoSitio.setText(R.string.sitio_por_escolher);
        } else if (viewModel.getMorada() != null) {
            binding.textoSitio.setText(viewModel.getMorada());
        } else {
            binding.textoSitio.setText(R.string.sitio_escolhido_sem_morada);
        }
    }

    /** Desenha o marcador e a zona de aviso no sítio escolhido. */
    private void desenharSitio() {
        binding.mapa.getOverlays().clear();
        binding.mapa.getOverlays().add(toquesNoMapa);
        if (viewModel.temSitio()) {
            Lugar previsao = new Lugar();
            previsao.nome = UtilInterface.lerTexto(binding.campoNome);
            previsao.latitude = viewModel.getLatitude();
            previsao.longitude = viewModel.getLongitude();
            String raio = UtilInterface.lerTexto(binding.campoRaio);
            previsao.raioMetros = Validacao.validarRaio(raio) == 0 ? Validacao.lerInteiro(raio) : RAIO_POR_DEFEITO;
            Mapa.desenharLugar(binding.mapa, previsao);
        }
        binding.mapa.invalidate();
    }

    private void mostrarProgresso(boolean aTrabalhar) {
        binding.progressoLocalizacao.setVisibility(aTrabalhar ? View.VISIBLE : View.GONE);
        binding.botaoLocalizacaoAtual.setEnabled(!aTrabalhar);
    }

    private void esconderTeclado() {
        InputMethodManager teclado = getSystemService(InputMethodManager.class);
        View foco = getCurrentFocus();
        if (teclado != null && foco != null) {
            teclado.hideSoftInputFromWindow(foco.getWindowToken(), 0);
        }
    }

    // ---------- Ciclo de vida do mapa ----------

    @Override
    protected void onResume() {
        super.onResume();
        binding.mapa.onResume();
    }

    @Override
    protected void onPause() {
        binding.mapa.onPause();
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        if (binding != null) {
            binding.mapa.onDetach();
        }
        super.onDestroy();
    }

    private static void escrever(EditText campo, String texto) {
        if (campo != null) {
            campo.setText(texto);
        }
    }

    // ---------- Guardar e eliminar ----------

    private void guardar() {
        String nome = UtilInterface.lerTexto(binding.campoNome);
        String raio = UtilInterface.lerTexto(binding.campoRaio);

        boolean temErros = UtilInterface.mostrarErro(binding.campoNome, Validacao.validarNomeLugar(nome));
        @StringRes int erroSitio = Validacao.validarSitio(viewModel.getLatitude(), viewModel.getLongitude());
        temErros |= UtilInterface.mostrarErro(binding.campoRua, erroSitio);
        temErros |= UtilInterface.mostrarErro(binding.campoRaio, Validacao.validarRaio(raio));
        if (temErros) {
            Snackbar.make(binding.getRoot(), R.string.erro_corrigir_campos, Snackbar.LENGTH_SHORT).show();
            return;
        }

        if (modoEscolher) {
            devolverLugar(nome, raio);
            return;
        }
        Lugar lugar = viewModel.getOriginal() != null ? viewModel.getOriginal() : new Lugar();
        lugar.nome = nome;
        lugar.latitude = viewModel.getLatitude();
        lugar.longitude = viewModel.getLongitude();
        lugar.morada = viewModel.getMorada();
        lugar.raioMetros = Validacao.lerInteiro(raio);

        binding.botaoGuardar.setEnabled(false);
        viewModel.guardar(lugar, guardado -> {
            if (guardado) {
                Toast.makeText(this, R.string.lugar_guardado, Toast.LENGTH_SHORT).show();
                finish();
            } else {
                binding.botaoGuardar.setEnabled(true);
                binding.campoNome.setError(getString(R.string.erro_nome_lugar_repetido));
                binding.campoNome.requestFocus();
            }
        });
    }

    private void devolverLugar(String nome, String raio) {
        Intent resultado = new Intent()
                .putExtra(RESULTADO_NOME, nome)
                .putExtra(RESULTADO_LATITUDE, viewModel.getLatitude().doubleValue())
                .putExtra(RESULTADO_LONGITUDE, viewModel.getLongitude().doubleValue())
                .putExtra(RESULTADO_RAIO, Validacao.lerInteiro(raio))
                .putExtra(RESULTADO_MORADA, viewModel.getMorada());
        setResult(RESULT_OK, resultado);
        finish();
    }

    private void confirmarEliminacao() {
        Lugar lugar = viewModel.getOriginal();
        if (lugar == null) {
            return;
        }
        viewModel.contarLembretes(lugar, total ->
                ConfirmarEliminarLugar.mostrar(this, lugar, total, () -> {
                    viewModel.eliminar(lugar);
                    Toast.makeText(this, R.string.lugar_eliminado, Toast.LENGTH_SHORT).show();
                    finish();
                }));
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_editar, menu);
        menu.findItem(R.id.acao_eliminar).setVisible(idLugar != 0);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == R.id.acao_eliminar) {
            confirmarEliminacao();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    @Override
    public boolean onSupportNavigateUp() {
        getOnBackPressedDispatcher().onBackPressed();
        return true;
    }
}
