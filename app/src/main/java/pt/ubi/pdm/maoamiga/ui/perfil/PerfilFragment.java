package pt.ubi.pdm.maoamiga.ui.perfil;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.DrawableRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;

import pt.ubi.pdm.maoamiga.BuildConfig;
import pt.ubi.pdm.maoamiga.R;
import pt.ubi.pdm.maoamiga.alarmes.GestorAlarmes;
import pt.ubi.pdm.maoamiga.alarmes.Notificacoes;
import pt.ubi.pdm.maoamiga.databinding.DialogoNomeBinding;
import pt.ubi.pdm.maoamiga.databinding.FragmentPerfilBinding;
import pt.ubi.pdm.maoamiga.localizacao.PermissoesLocalizacao;
import pt.ubi.pdm.maoamiga.remoto.LigacaoPaciente;
import pt.ubi.pdm.maoamiga.ui.comum.Biometria;
import pt.ubi.pdm.maoamiga.ui.comum.PedidoLocalizacao;
import pt.ubi.pdm.maoamiga.ui.comum.PessoaAdapter;
import pt.ubi.pdm.maoamiga.ui.entrada.CriarPerfilActivity;
import pt.ubi.pdm.maoamiga.ui.entrada.EntrarActivity;
import pt.ubi.pdm.maoamiga.util.UtilInterface;
import pt.ubi.pdm.maoamiga.util.Validacao;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.ArrayList;
import java.util.List;

/**
 * Perfil: alterar nome e PIN, impressão digital, cuidadores, histórico, estado das autorizações,
 * terminar sessão e apagar todos os dados.
 */
public class PerfilFragment extends Fragment {

    private FragmentPerfilBinding binding;
    private PerfilViewModel viewModel;
    private final PedidoLocalizacao pedidoLocalizacao = new PedidoLocalizacao(this, this::mostrarAutorizacoes);

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentPerfilBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(this).get(PerfilViewModel.class);

        viewModel.getNome().observe(getViewLifecycleOwner(), nome -> {
            binding.textoNome.setText(nome);
            binding.textoInicial.setText(nome.isEmpty() ? "" : nome.substring(0, 1).toUpperCase());
        });

        binding.botaoAlterarNome.setOnClickListener(v -> alterarNome());
        binding.botaoAlterarPin.setOnClickListener(v ->
                startActivity(CriarPerfilActivity.criarIntentAlterarPin(requireContext(), false)));
        binding.botaoHistorico.setOnClickListener(v ->
                startActivity(new Intent(requireContext(), HistoricoActivity.class)));
        binding.botaoAutorizarLocalizacao.setOnClickListener(v -> pedidoLocalizacao.pedir(requireContext(), true));
        binding.botaoDefinicoes.setOnClickListener(v -> abrirDefinicoesDaApp());
        binding.botaoTerminarSessao.setOnClickListener(v -> terminarSessao());
        binding.botaoApagarDados.setOnClickListener(v -> confirmarApagarTudo());

        boolean temBiometria = Biometria.disponivel(requireContext());
        binding.interruptorBiometria.setVisibility(temBiometria ? View.VISIBLE : View.GONE);
        binding.interruptorBiometria.setChecked(viewModel.isBiometriaAtiva());
        binding.interruptorBiometria.setOnCheckedChangeListener((botao, ativa) -> viewModel.definirBiometria(ativa));

        binding.textoVersao.setText(getString(R.string.versao_app, BuildConfig.VERSION_NAME));
        mostrarCuidadores();
    }

    private void mostrarCuidadores() {
        PessoaAdapter adapter = new PessoaAdapter(null, this::confirmarRemoverCuidador);
        binding.listaCuidadores.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.listaCuidadores.setAdapter(adapter);
        binding.botaoLigarCuidador.setOnClickListener(v ->
                startActivity(new Intent(requireContext(), LigarCuidadorActivity.class)));
        viewModel.getCuidadores().observe(getViewLifecycleOwner(), cuidadores -> {
            List<PessoaAdapter.Pessoa> pessoas = new ArrayList<>();
            for (LigacaoPaciente.Cuidador cuidador : cuidadores) {
                pessoas.add(new PessoaAdapter.Pessoa(cuidador.uid, cuidador.nome));
            }
            adapter.submitList(pessoas);
            binding.textoSemCuidadores.setVisibility(pessoas.isEmpty() ? View.VISIBLE : View.GONE);
        });
    }

    private void confirmarRemoverCuidador(PessoaAdapter.Pessoa pessoa) {
        UtilInterface.confirmar(requireContext(), R.string.remover_cuidador_titulo,
                getString(R.string.remover_cuidador_mensagem, pessoa.nome), R.string.remover,
                () -> viewModel.removerCuidador(new LigacaoPaciente.Cuidador(pessoa.id, pessoa.nome)));
    }

    @Override
    public void onResume() {
        super.onResume();
        // As autorizações podem ter mudado nas definições do telemóvel
        mostrarAutorizacoes();
        // Depois de ligar o primeiro cuidador já há conta: começa a ouvir a lista
        viewModel.ouvirCuidadores();
    }

    private void mostrarAutorizacoes() {
        if (binding == null) {
            return;
        }
        boolean notificacoes = Notificacoes.podeNotificar(requireContext());
        boolean alarmes = GestorAlarmes.podeAgendarExatos(requireContext());
        boolean localizacao = PermissoesLocalizacao.temTodas(requireContext());
        mostrarEstado(binding.textoEstadoNotificacoes, notificacoes,
                R.string.estado_notificacoes_sim, R.string.estado_notificacoes_nao);
        mostrarEstado(binding.textoEstadoAlarmes, alarmes,
                R.string.estado_alarmes_sim, R.string.estado_alarmes_nao);
        mostrarEstado(binding.textoEstadoLocalizacao, localizacao,
                R.string.estado_localizacao_sim, R.string.estado_localizacao_nao);
        binding.botaoAutorizarLocalizacao.setVisibility(localizacao ? View.GONE : View.VISIBLE);
    }

    private void mostrarEstado(TextView vista, boolean ok, @StringRes int textoSim, @StringRes int textoNao) {
        vista.setText(ok ? textoSim : textoNao);
        @DrawableRes int icone = ok ? R.drawable.ic_estado_ok : R.drawable.ic_estado_falta;
        vista.setCompoundDrawablesRelativeWithIntrinsicBounds(icone, 0, 0, 0);
    }

    private void abrirDefinicoesDaApp() {
        startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.fromParts("package", requireContext().getPackageName(), null)));
    }

    private void alterarNome() {
        DialogoNomeBinding dialogo = DialogoNomeBinding.inflate(getLayoutInflater());
        if (dialogo.campoNome.getEditText() != null) {
            dialogo.campoNome.getEditText().setText(viewModel.getNome().getValue());
        }
        AlertDialog janela = new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.alterar_nome)
                .setView(dialogo.getRoot())
                .setNegativeButton(R.string.cancelar, null)
                .setPositiveButton(R.string.guardar, null)
                .show();
        // O botão é ligado depois de show() para o diálogo não fechar quando há um erro
        janela.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String nome = UtilInterface.lerTexto(dialogo.campoNome);
            if (!UtilInterface.mostrarErro(dialogo.campoNome, Validacao.validarNomePessoa(nome))) {
                viewModel.alterarNome(nome);
                janela.dismiss();
            }
        });
    }

    private void terminarSessao() {
        viewModel.terminarSessao();
        startActivity(new Intent(requireContext(), EntrarActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK));
    }

    private void confirmarApagarTudo() {
        UtilInterface.confirmar(requireContext(), R.string.apagar_todos_dados_titulo,
                getString(R.string.apagar_todos_dados_mensagem), R.string.apagar_tudo,
                () -> viewModel.apagarTudo(() -> {
                    if (getActivity() != null) {
                        startActivity(new Intent(getActivity(), EntrarActivity.class)
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK));
                    }
                }));
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
