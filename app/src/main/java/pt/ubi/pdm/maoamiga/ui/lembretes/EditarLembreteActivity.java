package pt.ubi.pdm.maoamiga.ui.lembretes;

import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.content.Context;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.text.format.DateFormat;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.activity.OnBackPressedCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.Observer;
import androidx.lifecycle.ViewModelProvider;

import pt.ubi.pdm.maoamiga.R;
import pt.ubi.pdm.maoamiga.data.entity.Lembrete;
import pt.ubi.pdm.maoamiga.data.entity.Lugar;
import pt.ubi.pdm.maoamiga.databinding.ActivityEditarLembreteBinding;
import pt.ubi.pdm.maoamiga.localizacao.PermissoesLocalizacao;
import pt.ubi.pdm.maoamiga.ui.comum.PedidoLocalizacao;
import pt.ubi.pdm.maoamiga.ui.lugares.EditarLugarActivity;
import pt.ubi.pdm.maoamiga.util.FormatoLembrete;
import pt.ubi.pdm.maoamiga.util.UtilInterface;
import pt.ubi.pdm.maoamiga.util.Validacao;

import com.google.android.material.card.MaterialCardView;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.snackbar.Snackbar;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

/**
 * Criar (id = 0) ou editar um lembrete, num assistente de 3 passos (como nos wireframes):
 * 1. O quê (título, nota, categoria) → 2. Quando (hora ou local) → 3. Confirmar (resumo e como avisar).
 * Cada passo só avança se estiver válido; "voltar" recua um passo em vez de sair.
 * Também é usado pelo cuidador para os lembretes do paciente (criarIntentCuidador); aí os lugares
 * são os que o paciente já usa ou um novo marcado no mapa.
 */
public class EditarLembreteActivity extends AppCompatActivity {

    private static final String EXTRA_ID = "pt.ubi.pdm.maoamiga.EXTRA_ID_LEMBRETE";
    private static final String EXTRA_PACIENTE_ID = "pt.ubi.pdm.maoamiga.EXTRA_PACIENTE_ID";
    private static final String EXTRA_ID_REMOTO = "pt.ubi.pdm.maoamiga.EXTRA_ID_REMOTO";

    private static final int PASSO_O_QUE = 1;
    private static final int PASSO_QUANDO = 2;
    private static final int PASSO_CONFIRMAR = 3;

    /** Chips pela mesma ordem das constantes REPETE_* da classe Lembrete. */
    private static final int[] CHIPS_REPETICAO = {R.id.chip_uma_vez, R.id.chip_diario,
            R.id.chip_semanal, R.id.chip_intervalo};

    public static Intent criarIntent(Context context, long id) {
        return new Intent(context, EditarLembreteActivity.class).putExtra(EXTRA_ID, id);
    }

    /** Cuidador: criar (idRemoto == null) ou editar um lembrete por hora do paciente. */
    public static Intent criarIntentCuidador(Context context, String pacienteId, String idRemoto) {
        return new Intent(context, EditarLembreteActivity.class)
                .putExtra(EXTRA_PACIENTE_ID, pacienteId)
                .putExtra(EXTRA_ID_REMOTO, idRemoto);
    }

    private ActivityEditarLembreteBinding binding;
    private EditarLembreteViewModel viewModel;
    private long idLembrete;
    private String idRemoto;
    /** true ao editar um lembrete existente (do próprio telemóvel ou do paciente, no cuidador). */
    private boolean aEditar;
    /** Cartões pela mesma ordem das constantes CATEGORIA_* da classe Lembrete. */
    private MaterialCardView[] cartoesCategoria;
    private ArrayAdapter<String> adapterLugares;
    private final List<Lugar> lugares = new ArrayList<>();
    /** Cuidador: o lugar marcado no mapa volta para aqui e fica escolhido. */
    private final ActivityResultLauncher<Intent> escolherLugarNoMapa = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(), resultado -> {
                if (resultado.getResultCode() == RESULT_OK && resultado.getData() != null) {
                    viewModel.escolherLugarNovo(EditarLugarActivity.lerResultado(resultado.getData()));
                }
            });
    private final PedidoLocalizacao pedidoLocalizacao = new PedidoLocalizacao(this, this::atualizarAvisoLocalizacao);

    /** Enquanto não se está no primeiro passo, "voltar" recua um passo. */
    private final OnBackPressedCallback voltarUmPasso = new OnBackPressedCallback(false) {
        @Override
        public void handleOnBackPressed() {
            mostrarPasso(viewModel.getPasso() - 1);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        binding = ActivityEditarLembreteBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        UtilInterface.aplicarInsets(binding.getRoot());

        setSupportActionBar(binding.toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }
        idLembrete = getIntent().getLongExtra(EXTRA_ID, 0);
        idRemoto = getIntent().getStringExtra(EXTRA_ID_REMOTO);
        aEditar = idLembrete != 0 || idRemoto != null;
        setTitle(aEditar ? R.string.titulo_editar_lembrete : R.string.titulo_novo_lembrete);
        getOnBackPressedDispatcher().addCallback(this, voltarUmPasso);

        cartoesCategoria = new MaterialCardView[]{binding.cartaoMedicacao, binding.cartaoConsulta,
                binding.cartaoTarefa, binding.cartaoCompras, binding.cartaoOutro};
        adapterLugares = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, new ArrayList<>());
        adapterLugares.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        binding.spinnerLugar.setAdapter(adapterLugares);

        viewModel = new ViewModelProvider(this).get(EditarLembreteViewModel.class);
        String pacienteId = getIntent().getStringExtra(EXTRA_PACIENTE_ID);
        if (pacienteId != null) {
            viewModel.configurarCuidador(pacienteId);
            // O cuidador escolhe entre os lugares que o paciente já usa ou marca um novo no mapa
            binding.textoSemLugares.setText(R.string.sem_lugares_paciente);
            binding.botaoNovoLugar.setText(R.string.escolher_no_mapa);
        }
        configurarEventos();
        viewModel.getLugares().observe(this, this::atualizarLugares);

        // Só lê da base de dados na primeira vez; ao rodar o ecrã as Views guardam o que foi escrito
        if (aEditar && !viewModel.isCarregado()) {
            carregarLembrete();
        }
        atualizarCategorias();
        atualizarPaineis();
        atualizarBotoesDataHora();
        mostrarPasso(viewModel.getPasso());
    }

    @Override
    protected void onRestoreInstanceState(@NonNull Bundle savedInstanceState) {
        super.onRestoreInstanceState(savedInstanceState);
        // Os botões e chips só repõem a escolha agora: os painéis têm de acompanhar
        atualizarPaineis();
        if (viewModel.getPasso() == PASSO_CONFIRMAR) {
            preencherResumo();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        // A pessoa pode ter mudado as autorizações nas definições do telemóvel
        atualizarAvisoLocalizacao();
    }

    private void carregarLembrete() {
        LiveData<Lembrete> dados = viewModel.isModoCuidador()
                ? viewModel.carregarDoPaciente(idRemoto) : viewModel.carregar(idLembrete);
        dados.observe(this, new Observer<>() {
            @Override
            public void onChanged(Lembrete lembrete) {
                dados.removeObserver(this);
                if (lembrete == null) {
                    Toast.makeText(EditarLembreteActivity.this, R.string.erro_lembrete_nao_encontrado,
                            Toast.LENGTH_LONG).show();
                    finish();
                    return;
                }
                preencher(lembrete);
            }
        });
    }

    private void configurarEventos() {
        UtilInterface.limparErroAoEscrever(binding.campoTitulo);
        UtilInterface.limparErroAoEscrever(binding.campoDescricao);
        UtilInterface.limparErroAoEscrever(binding.campoIntervalo);

        for (int i = 0; i < cartoesCategoria.length; i++) {
            int categoria = i;
            cartoesCategoria[i].setOnClickListener(v -> {
                viewModel.setCategoria(categoria);
                atualizarCategorias();
            });
        }

        binding.grupoGatilho.addOnButtonCheckedListener((grupo, id, marcado) -> atualizarPaineis());
        binding.grupoRepeticaoLocal.setOnCheckedStateChangeListener((grupo, ids) -> atualizarExplicacaoRepeticaoLocal());
        binding.grupoRepeticao.setOnCheckedStateChangeListener((grupo, ids) -> {
            binding.erroData.setVisibility(View.GONE);
            atualizarPaineis();
        });
        binding.grupoAlerta.addOnButtonCheckedListener((grupo, id, marcado) -> atualizarExplicacaoAlerta());

        binding.spinnerLugar.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                if (position >= 0 && position < lugares.size()) {
                    viewModel.setLugarSelecionado(lugares.get(position).id);
                    binding.erroLugar.setVisibility(View.GONE);
                }
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });

        binding.botaoData.setOnClickListener(v -> escolherData());
        binding.botaoHora.setOnClickListener(v -> escolherHora());
        binding.botaoNovoLugar.setOnClickListener(v -> {
            if (viewModel.isModoCuidador()) {
                escolherLugarNoMapa.launch(EditarLugarActivity.criarIntentEscolher(this));
            } else {
                startActivity(EditarLugarActivity.criarIntent(this, 0));
            }
        });
        binding.botaoAutorizarLocalizacao.setOnClickListener(v -> pedidoLocalizacao.pedir(this, true));
        binding.botaoAlterarOQue.setOnClickListener(v -> mostrarPasso(PASSO_O_QUE));
        binding.botaoAlterarQuando.setOnClickListener(v -> mostrarPasso(PASSO_QUANDO));
        binding.botaoContinuar.setOnClickListener(v -> continuar());
    }

    // ---------- Passos ----------

    private void mostrarPasso(int passo) {
        viewModel.setPasso(passo);
        binding.passoOQue.setVisibility(passo == PASSO_O_QUE ? View.VISIBLE : View.GONE);
        binding.passoQuando.setVisibility(passo == PASSO_QUANDO ? View.VISIBLE : View.GONE);
        binding.passoConfirmar.setVisibility(passo == PASSO_CONFIRMAR ? View.VISIBLE : View.GONE);

        View[] barras = {binding.barraPasso1, binding.barraPasso2, binding.barraPasso3};
        for (int i = 0; i < barras.length; i++) {
            int cor = ContextCompat.getColor(this, i < passo ? R.color.azul : R.color.borda);
            barras[i].setBackgroundTintList(ColorStateList.valueOf(cor));
        }

        int[] nomes = {R.string.passo_o_que, R.string.passo_quando, R.string.passo_confirmar};
        int[] perguntas = {R.string.pergunta_o_que, R.string.pergunta_quando, R.string.pergunta_confirmar};
        binding.textoPasso.setText(getString(R.string.passo_n_de_3, passo, getString(nomes[passo - 1])));
        binding.textoPergunta.setText(perguntas[passo - 1]);
        binding.botaoContinuar.setText(passo == PASSO_CONFIRMAR ? R.string.guardar_lembrete : R.string.continuar);

        if (passo == PASSO_CONFIRMAR) {
            preencherResumo();
        }
        voltarUmPasso.setEnabled(passo > PASSO_O_QUE);
        binding.scroll.scrollTo(0, 0);
    }

    /** O passo atual só avança se estiver válido; no último passo, guarda. */
    private void continuar() {
        switch (viewModel.getPasso()) {
            case PASSO_O_QUE:
                if (validarOQue()) {
                    mostrarPasso(PASSO_QUANDO);
                }
                break;
            case PASSO_QUANDO:
                if (validarQuando()) {
                    mostrarPasso(PASSO_CONFIRMAR);
                }
                break;
            default:
                guardar();
        }
    }

    // ---------- Validação ----------

    private boolean validarOQue() {
        boolean temErros = UtilInterface.mostrarErro(binding.campoTitulo,
                Validacao.validarTitulo(UtilInterface.lerTexto(binding.campoTitulo)));
        temErros |= UtilInterface.mostrarErro(binding.campoDescricao,
                Validacao.validarDescricao(UtilInterface.lerTexto(binding.campoDescricao)));
        if (temErros) {
            avisarErro(binding.campoTitulo.getError() != null ? binding.campoTitulo : binding.campoDescricao);
        }
        return !temErros;
    }

    private boolean validarQuando() {
        binding.erroData.setVisibility(View.GONE);
        binding.erroLugar.setVisibility(View.GONE);
        if (porLocal()) {
            if (lugares.isEmpty() || viewModel.getLugarSelecionado() == null) {
                binding.erroLugar.setVisibility(View.VISIBLE);
                avisarErro(binding.painelLocal);
                return false;
            }
            return true;
        }
        int repeticao = repeticaoEscolhida();
        if (repeticao == Lembrete.REPETE_INTERVALO && UtilInterface.mostrarErro(binding.campoIntervalo,
                Validacao.validarIntervalo(UtilInterface.lerTexto(binding.campoIntervalo)))) {
            avisarErro(binding.campoIntervalo);
            return false;
        }
        int erro = Validacao.validarDataHora(viewModel.getDataHora(), repeticao, System.currentTimeMillis());
        if (erro != 0) {
            binding.erroData.setText(erro);
            binding.erroData.setVisibility(View.VISIBLE);
            avisarErro(binding.painelHora);
            return false;
        }
        return true;
    }

    private void avisarErro(View campo) {
        campo.requestFocus();
        Snackbar.make(binding.getRoot(), R.string.erro_corrigir_campos, Snackbar.LENGTH_SHORT).show();
    }

    // ---------- Formulário ----------

    /** Copia os valores do lembrete guardado para o formulário. */
    private void preencher(Lembrete lembrete) {
        viewModel.definirOriginal(lembrete);
        setTextoCampo(binding.campoTitulo.getEditText(), lembrete.titulo);
        setTextoCampo(binding.campoDescricao.getEditText(), lembrete.descricao);
        binding.grupoGatilho.check(lembrete.porLocal() ? R.id.botao_por_local : R.id.botao_por_hora);
        binding.grupoRepeticao.check(CHIPS_REPETICAO[limitar(lembrete.repeticao, CHIPS_REPETICAO.length)]);
        if (lembrete.intervaloHoras > 0) {
            setTextoCampo(binding.campoIntervalo.getEditText(), String.valueOf(lembrete.intervaloHoras));
        }
        binding.grupoEvento.check(lembrete.eventoLocal == Lembrete.EVENTO_SAIR ? R.id.botao_ao_sair : R.id.botao_ao_chegar);
        if (lembrete.porLocal()) {
            binding.grupoRepeticaoLocal.check(lembrete.repeticao == Lembrete.REPETE_NUNCA
                    ? R.id.chip_local_uma_vez : R.id.chip_local_sempre);
        }
        binding.grupoAlerta.check(lembrete.modoAlerta == Lembrete.ALERTA_ALARME ? R.id.botao_alarme : R.id.botao_notificacao);
        selecionarLugarAtual();
        atualizarCategorias();
        atualizarPaineis();
        atualizarBotoesDataHora();
    }

    /**
     * Cria (ou atualiza) o lembrete a partir do que está no formulário.
     * Usado no resumo do passo 3 e ao guardar, para os dois mostrarem exatamente o mesmo.
     */
    private Lembrete lerFormulario() {
        Lembrete lembrete = viewModel.getOriginal() != null ? viewModel.getOriginal() : new Lembrete();
        String descricao = UtilInterface.lerTexto(binding.campoDescricao);
        lembrete.titulo = UtilInterface.lerTexto(binding.campoTitulo);
        lembrete.descricao = descricao.isEmpty() ? null : descricao;
        lembrete.categoria = viewModel.getCategoria();
        lembrete.modoAlerta = binding.grupoAlerta.getCheckedButtonId() == R.id.botao_alarme
                ? Lembrete.ALERTA_ALARME : Lembrete.ALERTA_NOTIFICACAO;
        lembrete.ativo = true;
        if (porLocal()) {
            lembrete.tipoGatilho = Lembrete.GATILHO_LOCAL;
            lembrete.lugarId = viewModel.getLugarSelecionado();
            lembrete.eventoLocal = binding.grupoEvento.getCheckedButtonId() == R.id.botao_ao_sair
                    ? Lembrete.EVENTO_SAIR : Lembrete.EVENTO_ENTRAR;
            // Nos lembretes por local, "Sempre que lá passar" guarda-se como REPETE_DIARIO (repete);
            // não há hora, por isso a CalculadoraOcorrencias não é usada para eles.
            lembrete.repeticao = binding.grupoRepeticaoLocal.getCheckedChipId() == R.id.chip_local_sempre
                    ? Lembrete.REPETE_DIARIO : Lembrete.REPETE_NUNCA;
            lembrete.intervaloHoras = 0;
        } else {
            lembrete.tipoGatilho = Lembrete.GATILHO_HORA;
            lembrete.lugarId = null;
            lembrete.dataHoraInicio = viewModel.getDataHora();
            lembrete.repeticao = repeticaoEscolhida();
            Integer horas = Validacao.lerInteiro(UtilInterface.lerTexto(binding.campoIntervalo));
            lembrete.intervaloHoras = lembrete.repeticao == Lembrete.REPETE_INTERVALO && horas != null ? horas : 0;
        }
        return lembrete;
    }

    private void preencherResumo() {
        Lembrete lembrete = lerFormulario();
        binding.resumoOQue.setText(getString(R.string.resumo_o_que, lembrete.titulo,
                FormatoLembrete.nomeCategoria(this, lembrete.categoria)));
        binding.resumoQuando.setText(FormatoLembrete.descreverGatilho(this, lembrete, nomeDoLugar(lembrete.lugarId)));
    }

    private String nomeDoLugar(Long lugarId) {
        if (lugarId != null) {
            for (Lugar lugar : lugares) {
                if (lugar.id == lugarId) {
                    return lugar.nome;
                }
            }
        }
        return null;
    }

    private static void setTextoCampo(EditText campo, String texto) {
        if (campo != null) {
            campo.setText(texto);
        }
    }

    private void atualizarCategorias() {
        for (int i = 0; i < cartoesCategoria.length; i++) {
            cartoesCategoria[i].setChecked(i == viewModel.getCategoria());
        }
    }

    private void atualizarLugares(List<Lugar> novos) {
        lugares.clear();
        lugares.addAll(novos);
        List<String> nomes = new ArrayList<>();
        for (Lugar lugar : novos) {
            nomes.add(lugar.nome);
        }
        adapterLugares.clear();
        adapterLugares.addAll(nomes);
        adapterLugares.notifyDataSetChanged();

        boolean semLugares = novos.isEmpty();
        binding.painelSemLugares.setVisibility(semLugares ? View.VISIBLE : View.GONE);
        binding.painelComLugares.setVisibility(semLugares ? View.GONE : View.VISIBLE);
        if (!semLugares && viewModel.getLugarSelecionado() == null) {
            viewModel.setLugarSelecionado(novos.get(0).id);
        }
        selecionarLugarAtual();
        if (viewModel.getPasso() == PASSO_CONFIRMAR) {
            preencherResumo(); // o nome do lugar só é conhecido agora
        }
    }

    private void selecionarLugarAtual() {
        Long selecionado = viewModel.getLugarSelecionado();
        if (selecionado == null) {
            return;
        }
        for (int i = 0; i < lugares.size(); i++) {
            if (lugares.get(i).id == selecionado) {
                binding.spinnerLugar.setSelection(i);
                return;
            }
        }
    }

    private boolean porLocal() {
        return binding.grupoGatilho.getCheckedButtonId() == R.id.botao_por_local;
    }

    private int repeticaoEscolhida() {
        return indiceDoChip(binding.grupoRepeticao, CHIPS_REPETICAO, Lembrete.REPETE_NUNCA);
    }

    private void atualizarPaineis() {
        boolean local = porLocal();
        binding.painelHora.setVisibility(local ? View.GONE : View.VISIBLE);
        binding.painelLocal.setVisibility(local ? View.VISIBLE : View.GONE);
        binding.campoIntervalo.setVisibility(repeticaoEscolhida() == Lembrete.REPETE_INTERVALO ? View.VISIBLE : View.GONE);
        atualizarExplicacaoRepeticaoLocal();
        atualizarAvisoLocalizacao();
        atualizarExplicacaoAlerta();
    }

    private void atualizarExplicacaoRepeticaoLocal() {
        binding.explicacaoRepeticaoLocal.setText(binding.grupoRepeticaoLocal.getCheckedChipId() == R.id.chip_local_sempre
                ? R.string.explicacao_local_sempre : R.string.explicacao_local_uma_vez);
    }

    private void atualizarAvisoLocalizacao() {
        // No cuidador não interessa: a localização usada é a do telemóvel do paciente
        boolean falta = porLocal() && !viewModel.isModoCuidador() && !PermissoesLocalizacao.temTodas(this);
        binding.cartaoAvisoLocalizacao.setVisibility(falta ? View.VISIBLE : View.GONE);
    }

    private void atualizarExplicacaoAlerta() {
        boolean alarme = binding.grupoAlerta.getCheckedButtonId() == R.id.botao_alarme;
        binding.textoExplicacaoAlerta.setText(alarme ? R.string.explicacao_alarme : R.string.explicacao_notificacao);
    }

    private void atualizarBotoesDataHora() {
        binding.botaoData.setText(FormatoLembrete.formatarData(viewModel.getDataHora()));
        binding.botaoHora.setText(FormatoLembrete.formatarHora(this, viewModel.getDataHora()));
    }

    private void escolherData() {
        Calendar atual = Calendar.getInstance();
        atual.setTimeInMillis(viewModel.getDataHora());
        DatePickerDialog dialogo = new DatePickerDialog(this, (picker, ano, mes, dia) -> {
            Calendar novo = Calendar.getInstance();
            novo.setTimeInMillis(viewModel.getDataHora());
            novo.set(ano, mes, dia);
            viewModel.setDataHora(novo.getTimeInMillis());
            binding.erroData.setVisibility(View.GONE);
            atualizarBotoesDataHora();
        }, atual.get(Calendar.YEAR), atual.get(Calendar.MONTH), atual.get(Calendar.DAY_OF_MONTH));
        // Não deixa escolher dias que já passaram
        dialogo.getDatePicker().setMinDate(System.currentTimeMillis() - 1000);
        dialogo.show();
    }

    private void escolherHora() {
        Calendar atual = Calendar.getInstance();
        atual.setTimeInMillis(viewModel.getDataHora());
        new TimePickerDialog(this, (picker, hora, minuto) -> {
            Calendar novo = Calendar.getInstance();
            novo.setTimeInMillis(viewModel.getDataHora());
            novo.set(Calendar.HOUR_OF_DAY, hora);
            novo.set(Calendar.MINUTE, minuto);
            novo.set(Calendar.SECOND, 0);
            novo.set(Calendar.MILLISECOND, 0);
            viewModel.setDataHora(novo.getTimeInMillis());
            binding.erroData.setVisibility(View.GONE);
            atualizarBotoesDataHora();
        }, atual.get(Calendar.HOUR_OF_DAY), atual.get(Calendar.MINUTE), DateFormat.is24HourFormat(this)).show();
    }

    /** Volta a validar tudo (o passo 1 pode ter sido alterado depois) e guarda. */
    private void guardar() {
        if (!validarOQue()) {
            mostrarPasso(PASSO_O_QUE);
            return;
        }
        if (!validarQuando()) {
            mostrarPasso(PASSO_QUANDO);
            return;
        }
        Lembrete lembrete = lerFormulario();
        binding.botaoContinuar.setEnabled(false);
        boolean semLocalizacao = lembrete.porLocal() && !viewModel.isModoCuidador()
                && !PermissoesLocalizacao.temTodas(this);
        viewModel.guardar(lembrete, () -> {
            Toast.makeText(this, semLocalizacao ? R.string.lembrete_guardado_sem_localizacao
                    : R.string.lembrete_guardado, Toast.LENGTH_LONG).show();
            finish();
        });
    }

    private static int indiceDoChip(ChipGroup grupo, int[] chips, int porDefeito) {
        int escolhido = grupo.getCheckedChipId();
        for (int i = 0; i < chips.length; i++) {
            if (chips[i] == escolhido) {
                return i;
            }
        }
        return porDefeito;
    }

    private static int limitar(int indice, int tamanho) {
        return Math.max(0, Math.min(indice, tamanho - 1));
    }

    private void confirmarEliminacao() {
        Lembrete lembrete = viewModel.getOriginal();
        if (lembrete == null) {
            return;
        }
        UtilInterface.confirmarEliminacao(this, R.string.eliminar_lembrete_titulo,
                getString(R.string.eliminar_lembrete_mensagem, lembrete.titulo),
                () -> {
                    viewModel.eliminar(lembrete);
                    Toast.makeText(this, R.string.lembrete_eliminado, Toast.LENGTH_SHORT).show();
                    finish();
                });
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_editar, menu);
        menu.findItem(R.id.acao_eliminar).setVisible(aEditar);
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

    /** A seta da barra de cima faz o mesmo que "voltar": recua um passo ou sai. */
    @Override
    public boolean onSupportNavigateUp() {
        getOnBackPressedDispatcher().onBackPressed();
        return true;
    }
}
