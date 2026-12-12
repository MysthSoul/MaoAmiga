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

/** Base de dados local (Room). */
@Database(entities = {Lembrete.class, Lugar.class, Registo.class}, version = 4, exportSchema = false)
public abstract class BaseDados extends RoomDatabase {

    private static final String NOME_FICHEIRO = "mao_amiga.db";

    /** Executor para as escritas, porque o Room não deixa escrever na thread principal. */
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
                            // Como ainda não há versões publicadas, ao mudar o esquema a base de dados é recriada.
                            // Numa versão publicada teríamos de escrever migrações.
                            .fallbackToDestructiveMigration()
                            .build();
                }
            }
        }
        return instancia;
    }
}
