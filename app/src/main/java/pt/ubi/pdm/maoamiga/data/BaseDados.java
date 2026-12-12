package pt.ubi.pdm.maoamiga.data;

import android.content.Context;

import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;

import pt.ubi.pdm.maoamiga.data.dao.LembreteDao;
import pt.ubi.pdm.maoamiga.data.dao.LugarDao;
import pt.ubi.pdm.maoamiga.data.dao.RegistoDao;
import pt.ubi.pdm.maoamiga.data.entity.Lembrete;
import pt.ubi.pdm.maoamiga.data.entity.Lugar;
import pt.ubi.pdm.maoamiga.data.entity.Registo;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Base de dados local (Room sobre SQLite). Os dados ficam no telemóvel e mantêm-se
 * depois de fechar a app ou de reiniciar o telemóvel.
 */
@Database(entities = {Lembrete.class, Lugar.class, Registo.class}, version = 4, exportSchema = false)
public abstract class BaseDados extends RoomDatabase {

    private static final String NOME_FICHEIRO = "mao_amiga.db";

    /** O Room não permite escrever na thread principal: as escritas são feitas aqui. */
    public static final ExecutorService EXECUTOR = Executors.newFixedThreadPool(4);

    private static volatile BaseDados instancia;

    public abstract LembreteDao lembreteDao();

    public abstract LugarDao lugarDao();

    public abstract RegistoDao registoDao();

    public static BaseDados obter(Context context) {
        if (instancia == null) {
            synchronized (BaseDados.class) {
                if (instancia == null) {
                    instancia = Room.databaseBuilder(context.getApplicationContext(),
                                    BaseDados.class, NOME_FICHEIRO)
                            // Ainda não há versões publicadas: ao mudar o esquema recomeça-se do zero.
                            // Numa versão publicada, isto seria substituído por migrações (Migration).
                            .fallbackToDestructiveMigration()
                            .build();
                }
            }
        }
        return instancia;
    }
}
