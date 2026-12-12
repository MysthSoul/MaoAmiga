package pt.ubi.pdm.maoamiga.remoto;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

/** Paciente: recebe os lembretes alterados pelo cuidador mesmo com a app fechada. */
public class SincronizarWorker extends Worker {

    public SincronizarWorker(@NonNull Context context, @NonNull WorkerParameters parametros) {
        super(context, parametros);
    }

    @NonNull
    @Override
    public Result doWork() {
        return SincronizacaoPaciente.puxar(getApplicationContext()) ? Result.success() : Result.retry();
    }
}
