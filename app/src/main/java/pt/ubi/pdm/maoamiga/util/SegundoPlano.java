package pt.ubi.pdm.maoamiga.util;

import android.os.Handler;
import android.os.Looper;

import pt.ubi.pdm.maoamiga.data.BaseDados;

import java.util.function.Supplier;

/**
 * Corre um trabalho demorado fora da thread principal e entrega o resultado na thread principal,
 * para a interface não bloquear (ex.: calcular o hash do PIN).
 */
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
