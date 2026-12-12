package pt.ubi.pdm.maoamiga.util;

import android.content.Context;
import android.text.format.DateFormat;

import pt.ubi.pdm.maoamiga.R;
import pt.ubi.pdm.maoamiga.data.entity.Lembrete;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

/**
 * Transforma os dados de um lembrete em texto para mostrar (ex.: "Todos os dias às 09:00").
 */
public final class FormatoLembrete {

    private FormatoLembrete() {
    }

    public static String formatarData(long instante) {
        return java.text.DateFormat.getDateInstance(java.text.DateFormat.MEDIUM).format(new Date(instante));
    }

    /** Ex.: "sábado, 21 de novembro". */
    public static String formatarDataLonga(long instante) {
        String padrao = DateFormat.getBestDateTimePattern(Locale.getDefault(), "EEEEdMMMM");
        return new SimpleDateFormat(padrao, Locale.getDefault()).format(new Date(instante));
    }

    /** Respeita a definição de 12/24 horas do telemóvel. */
    public static String formatarHora(Context context, long instante) {
        return DateFormat.getTimeFormat(context).format(new Date(instante));
    }

    public static String formatarDataHora(Context context, long instante) {
        return context.getString(R.string.formato_data_hora, formatarData(instante), formatarHora(context, instante));
    }

    /** "Já tomei" para medicação, "Feito" para o resto. */
    public static String rotuloFeito(Context context, int categoria) {
        return context.getString(categoria == Lembrete.CATEGORIA_MEDICACAO
                ? R.string.acao_ja_tomei : R.string.acao_feito);
    }

    public static String rotuloFeito(Context context, Lembrete lembrete) {
        return rotuloFeito(context, lembrete.categoria);
    }

    public static String nomeCategoria(Context context, int categoria) {
        String[] categorias = context.getResources().getStringArray(R.array.categorias);
        return categorias[Math.max(0, Math.min(categoria, categorias.length - 1))];
    }

    /** "Bom dia" até às 12h, "Boa tarde" até às 20h, "Boa noite" depois. */
    public static String saudacao(Context context, long agora) {
        Calendar calendario = Calendar.getInstance();
        calendario.setTimeInMillis(agora);
        int hora = calendario.get(Calendar.HOUR_OF_DAY);
        if (hora >= 6 && hora < 12) {
            return context.getString(R.string.saudacao_manha);
        } else if (hora >= 12 && hora < 20) {
            return context.getString(R.string.saudacao_tarde);
        }
        return context.getString(R.string.saudacao_noite);
    }

    /**
     * @param nomeLugar nome do lugar associado (só nos lembretes por local); pode ser null
     */
    public static String descreverGatilho(Context context, Lembrete lembrete, String nomeLugar) {
        if (lembrete.porLocal()) {
            String nome = nomeLugar != null ? nomeLugar : context.getString(R.string.lugar_desconhecido);
            int texto = lembrete.eventoLocal == Lembrete.EVENTO_SAIR
                    ? R.string.resumo_local_sair
                    : R.string.resumo_local_entrar;
            String descricao = context.getString(texto, nome);
            return lembrete.repeticao == Lembrete.REPETE_NUNCA
                    ? descricao : context.getString(R.string.resumo_local_sempre, descricao);
        }

        String data = formatarData(lembrete.dataHoraInicio);
        String hora = formatarHora(context, lembrete.dataHoraInicio);
        switch (lembrete.repeticao) {
            case Lembrete.REPETE_DIARIO:
                return context.getString(R.string.resumo_diario, hora);
            case Lembrete.REPETE_SEMANAL:
                String diaSemana = new SimpleDateFormat("EEEE", Locale.getDefault())
                        .format(new Date(lembrete.dataHoraInicio));
                return context.getString(R.string.resumo_semanal, diaSemana, hora);
            case Lembrete.REPETE_INTERVALO:
                return context.getString(R.string.resumo_intervalo, lembrete.intervaloHoras, data, hora);
            case Lembrete.REPETE_NUNCA:
            default:
                return context.getString(R.string.resumo_uma_vez, data, hora);
        }
    }
}
