package pt.ubi.pdm.maoamiga.util;

import android.os.Handler;
import android.os.Looper;

import pt.ubi.pdm.maoamiga.data.BaseDados;

import java.util.function.Supplier;

/** Corre um trabalho demorado em segundo plano e devolve o resultado na thread principal. */
public final class SegundoPlano {

    private static final Handler PRINCIPAL = new Handler(Looper.getMainLooper());

    private SegundoPlano() {
    }

    public static <T> void executar(Supplier<T> trabalho, Resposta<T> resultado) {
        BaseDados.EXECUTOR.execute(() -> {
            T valor = trabalho.get();
            PRINCIPAL.post(() -> resultado.receber(valor));
        });
    }
}
