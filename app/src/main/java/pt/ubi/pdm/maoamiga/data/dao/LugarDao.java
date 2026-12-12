package pt.ubi.pdm.maoamiga.data.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import pt.ubi.pdm.maoamiga.data.entity.Lugar;

import java.util.List;

@Dao
public interface LugarDao {

    @Insert
    long inserir(Lugar lugar);

    @Update
    void atualizar(Lugar lugar);

    @Delete
    void eliminar(Lugar lugar);

    @Query("SELECT * FROM lugares ORDER BY nome COLLATE NOCASE ASC")
    LiveData<List<Lugar>> obterTodos();

    @Query("SELECT * FROM lugares WHERE id = :id")
    LiveData<Lugar> obterPorId(long id);

    @Query("SELECT * FROM lugares WHERE id = :id")
    Lugar obterPorIdSync(long id);

    @Query("SELECT * FROM lugares")
    List<Lugar> obterTodosSync();

    /** Quantos outros lugares (sem contar com idIgnorar) já têm este nome. */
    @Query("SELECT COUNT(*) FROM lugares WHERE nome = :nome COLLATE NOCASE AND id != :idIgnorar")
    int contarComNomeSync(String nome, long idIgnorar);

    @Query("SELECT COUNT(*) FROM lembretes WHERE lugarId = :lugarId")
    int contarLembretesSync(long lugarId);
}
