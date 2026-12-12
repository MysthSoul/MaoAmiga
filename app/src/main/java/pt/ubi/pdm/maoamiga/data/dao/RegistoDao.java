package pt.ubi.pdm.maoamiga.data.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;

import pt.ubi.pdm.maoamiga.data.entity.Registo;
import pt.ubi.pdm.maoamiga.data.model.RegistoComTitulo;

import java.util.List;

@Dao
public interface RegistoDao {

    @Insert
    long inserir(Registo registo);

    /** Registos das ocorrências previstas entre os dois instantes (ex.: o dia de hoje). */
    @Query("SELECT * FROM registos WHERE dataHoraPrevista >= :inicio AND dataHoraPrevista < :fim")
    LiveData<List<Registo>> obterEntre(long inicio, long fim);

    @Query("SELECT COUNT(*) FROM registos WHERE lembreteId = :lembreteId "
            + "AND dataHoraPrevista = :previsto AND estado = 0")
    int contarFeitosSync(long lembreteId, long previsto);

    @Query("SELECT * FROM registos WHERE dataHoraPrevista >= :inicio")
    List<Registo> obterDesdeSync(long inicio);

    @Query("SELECT registos.*, lembretes.titulo AS titulo FROM registos "
            + "INNER JOIN lembretes ON lembretes.id = registos.lembreteId "
            + "ORDER BY registos.dataHoraResposta DESC LIMIT :limite")
    LiveData<List<RegistoComTitulo>> obterHistorico(int limite);
}
