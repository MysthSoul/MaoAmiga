package pt.ubi.pdm.maoamiga.data.entity;

import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;

/**
 * Histórico: a resposta dada a uma ocorrência de um lembrete (feito ou adiado).
 */
@Entity(tableName = "registos",
        foreignKeys = @ForeignKey(entity = Lembrete.class,
                parentColumns = "id",
                childColumns = "lembreteId",
                onDelete = ForeignKey.CASCADE),
        indices = {@Index("lembreteId"), @Index("dataHoraPrevista")})
public class Registo {

    public static final int ESTADO_FEITO = 0;
    public static final int ESTADO_ADIADO = 1;

    @PrimaryKey(autoGenerate = true)
    public long id;

    public long lembreteId;

    /** Quando o lembrete devia ter sido cumprido. Identifica a ocorrência. */
    public long dataHoraPrevista;

    public int estado;

    /** Quando a pessoa respondeu. */
    public long dataHoraResposta;
}
