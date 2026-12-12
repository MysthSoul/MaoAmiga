package pt.ubi.pdm.maoamiga.data.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import pt.ubi.pdm.maoamiga.data.entity.Lembrete;

import java.util.List;

/**
 * Acesso à tabela de lembretes.
 * Os métodos que devolvem LiveData correm em segundo plano automaticamente;
 * os métodos terminados em "Sync" têm de ser chamados fora da thread principal.
 */
@Dao
public interface LembreteDao {

    @Insert
    long inserir(Lembrete lembrete);

    @Update
    void atualizar(Lembrete lembrete);

    @Delete
    void eliminar(Lembrete lembrete);

    @Query("SELECT * FROM lembretes ORDER BY ativo DESC, tipoGatilho ASC, dataHoraInicio ASC, titulo COLLATE NOCASE ASC")
    LiveData<List<Lembrete>> obterTodos();

    @Query("SELECT * FROM lembretes WHERE id = :id")
    LiveData<Lembrete> obterPorId(long id);

    @Query("SELECT * FROM lembretes WHERE id = :id")
    Lembrete obterPorIdSync(long id);

    @Query("SELECT * FROM lembretes WHERE ativo = 1")
    List<Lembrete> obterAtivosSync();

    @Query("SELECT * FROM lembretes WHERE idRemoto = :idRemoto")
    Lembrete obterPorIdRemotoSync(String idRemoto);

    @Query("SELECT * FROM lembretes")
    List<Lembrete> obterTodosSync();

    @Query("SELECT * FROM lembretes WHERE lugarId = :lugarId")
    List<Lembrete> obterPorLugarSync(long lugarId);
}
