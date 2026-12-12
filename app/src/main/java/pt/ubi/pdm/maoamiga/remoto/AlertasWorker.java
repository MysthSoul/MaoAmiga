package pt.ubi.pdm.maoamiga.remoto;

import android.content.Context;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import pt.ubi.pdm.maoamiga.alarmes.Notificacoes;

import com.google.android.gms.tasks.Tasks;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.QuerySnapshot;

import java.util.concurrent.TimeUnit;

/**
 * Cuidador: procura alertas novos de todos os pacientes que acompanha e mostra uma notificação
 * por cada um. Sem Cloud Functions (plano pago) não há notificações "push"; esta verificação
 * periódica é a alternativa gratuita.
 */
public class AlertasWorker extends Worker {

    private static final String TAG = "AlertasWorker";
    private static final long TEMPO_MAXIMO_PEDIDO_S = 30;

    public AlertasWorker(@NonNull Context context, @NonNull WorkerParameters parametros) {
        super(context, parametros);
    }

    @NonNull
    @Override
    public Result doWork() {
        Context context = getApplicationContext();
        String uid = ContaCuidador.uidCuidador();
        if (uid == null) {
            return Result.success();
        }
        long ultimo = Papel.ultimoAlertaNotificado(context);
        long maisRecente = ultimo;
        try {
            QuerySnapshot pacientes = esperar(CuidadorRepository.consultaPacientes(uid).get());
            for (DocumentSnapshot paciente : pacientes.getDocuments()) {
                String nome = paciente.getString(CaminhosFirestore.NOME);
                QuerySnapshot alertas = esperar(CaminhosFirestore.alertas(paciente.getId())
                        .whereGreaterThan(ConversorRemoto.CRIADO_EM, ultimo).get());
                for (DocumentSnapshot alerta : alertas.getDocuments()) {
                    if (Boolean.TRUE.equals(alerta.getBoolean(ConversorRemoto.VISTO))) {
                        continue;
                    }
                    Long criadoEm = alerta.getLong(ConversorRemoto.CRIADO_EM);
                    Long previsto = alerta.getLong(ConversorRemoto.PREVISTO);
                    Notificacoes.mostrarAlertaCuidador(context, paciente.getId(), nome,
                            alerta.getString(ConversorRemoto.TITULO), previsto == null ? 0 : previsto);
                    if (criadoEm != null) {
                        maisRecente = Math.max(maisRecente, criadoEm);
                    }
                }
            }
        } catch (Exception e) {
            Log.w(TAG, "Verificação de alertas falhou", e);
            return Result.retry();
        }
        Papel.definirUltimoAlertaNotificado(context, maisRecente);
        return Result.success();
    }

    private static <T> T esperar(com.google.android.gms.tasks.Task<T> tarefa) throws Exception {
        return Tasks.await(tarefa, TEMPO_MAXIMO_PEDIDO_S, TimeUnit.SECONDS);
    }
}
