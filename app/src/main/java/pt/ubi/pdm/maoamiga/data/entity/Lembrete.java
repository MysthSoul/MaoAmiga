package pt.ubi.pdm.maoamiga.data.entity;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;

/**
 * Um lembrete. Pode tocar a uma hora (com ou sem repetição) ou ao chegar/sair de um Lugar.
 * Se o lugar associado for eliminado, o lembrete também é eliminado (CASCADE).
 */
@Entity(tableName = "lembretes",
        foreignKeys = @ForeignKey(entity = Lugar.class,
                parentColumns = "id",
                childColumns = "lugarId",
                onDelete = ForeignKey.CASCADE),
        indices = {@Index("lugarId"), @Index(value = "idRemoto", unique = true)})
public class Lembrete {

    public static final int GATILHO_HORA = 0;
    public static final int GATILHO_LOCAL = 1;

    // A ordem tem de coincidir com CHIPS_REPETICAO em EditarLembreteActivity
    public static final int REPETE_NUNCA = 0;
    public static final int REPETE_DIARIO = 1;
    public static final int REPETE_SEMANAL = 2;
    public static final int REPETE_INTERVALO = 3;

    public static final int EVENTO_ENTRAR = 0;
    public static final int EVENTO_SAIR = 1;

    public static final int ALERTA_NOTIFICACAO = 0;
    public static final int ALERTA_ALARME = 1;

    // A ordem tem de coincidir com o array "categorias" (strings.xml) e com CHIPS_CATEGORIA
    public static final int CATEGORIA_MEDICACAO = 0;
    public static final int CATEGORIA_CONSULTA = 1;
    public static final int CATEGORIA_TAREFA = 2;
    public static final int CATEGORIA_COMPRAS = 3;
    public static final int CATEGORIA_OUTRO = 4;

    @PrimaryKey(autoGenerate = true)
    public long id;

    /**
     * Identificador partilhado com o cuidador (id do documento no Firestore). Gerado ao criar,
     * mesmo sem cuidador, para o lembrete poder ser enviado mais tarde sem mudar de identidade.
     */
    public String idRemoto;

    @NonNull
    public String titulo = "";

    public String descricao;

    public int categoria = CATEGORIA_MEDICACAO;

    public int tipoGatilho = GATILHO_HORA;

    /** Primeira ocorrência, em milissegundos. Só usado nos lembretes por hora. */
    public long dataHoraInicio;

    public int repeticao = REPETE_NUNCA;

    /** Só usado quando repeticao == REPETE_INTERVALO. */
    public int intervaloHoras;

    /** Só usado nos lembretes por local. */
    public Long lugarId;

    public int eventoLocal = EVENTO_ENTRAR;

    public int modoAlerta = ALERTA_NOTIFICACAO;

    public boolean ativo = true;

    /** Nome de quem criou o lembrete (mostrado no ecrã de alarme). */
    public String criadoPor;

    public long criadoEm;

    public long atualizadoEm;

    public boolean porHora() {
        return tipoGatilho == GATILHO_HORA;
    }

    public boolean porLocal() {
        return tipoGatilho == GATILHO_LOCAL;
    }
}
