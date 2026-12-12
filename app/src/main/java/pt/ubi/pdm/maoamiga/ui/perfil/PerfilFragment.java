package pt.ubi.pdm.maoamiga.ui.perfil;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;

import pt.ubi.pdm.maoamiga.BuildConfig;
import pt.ubi.pdm.maoamiga.R;
import pt.ubi.pdm.maoamiga.databinding.DialogoNomeBinding;
import pt.ubi.pdm.maoamiga.databinding.FragmentPerfilBinding;
import pt.ubi.pdm.maoamiga.remoto.LigacaoPaciente;
import pt.ubi.pdm.maoamiga.ui.comum.Biometria;
import pt.ubi.pdm.maoamiga.ui.comum.PessoaAdapter;
import pt.ubi.pdm.maoamiga.ui.cuidador.ContaCuidadorActivity;
import pt.ubi.pdm.maoamiga.ui.entrada.CriarPerfilActivity;
import pt.ubi.pdm.maoamiga.ui.entrada.EntrarActivity;
import pt.ubi.pdm.maoamiga.util.Tema;
import pt.ubi.pdm.maoamiga.util.UtilInterface;
import pt.ubi.pdm.maoamiga.util.Validacao;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.ArrayList;
import java.util.List;

/**
 * Perfil: alterar nome e PIN, impressão digital, cuidadores, histórico, aparência (clara/escura),
 * terminar sessão, mudar para o modo cuidador e apagar todos os dados.
 * As autorizações (notificações, alarmes, localização) são pedidas onde fazem falta, não aqui.
 */
public class PerfilFragment extends Fragment {

    private FragmentPerfilBinding binding;
    private PerfilViewModel viewModel;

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
        binding.botaoAparencia.setText(getString(R.string.aparencia_atual, getString(Tema.nome(Tema.obter(requireContext())))));
        binding.botaoAparencia.setOnClickListener(v -> Tema.escolher(requireContext()));
        binding.botaoMudarParaCuidador.setOnClickListener(v -> confirmarMudarParaCuidador());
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
        // Depois de ligar o primeiro cuidador já há conta: começa a ouvir a lista
        viewModel.ouvirCuidadores();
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

    /** Para quem escolheu «É para mim» por engano: apaga os dados do paciente e passa à conta de cuidador. */
    private void confirmarMudarParaCuidador() {
        UtilInterface.confirmar(requireContext(), R.string.mudar_para_cuidador_titulo,
                getString(R.string.mudar_para_cuidador_mensagem), R.string.mudar_para_cuidador,
                () -> viewModel.apagarTudo(() -> {
                    if (getActivity() != null) {
                        startActivity(new Intent(getActivity(), ContaCuidadorActivity.class)
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK));
                    }
                }));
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
