package pt.ubi.pdm.maoamiga.data.entity;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

/**
 * Um lugar guardado (ex.: "Farmácia Central"), usado pelos lembretes por local.
 */
@Entity(tableName = "lugares")
public class Lugar {

    @PrimaryKey(autoGenerate = true)
    public long id;

    @NonNull
    public String nome = "";

    public double latitude;

    public double longitude;

    /** Rua do sítio escolhido, só para mostrar (pode faltar se não havia internet). */
    @Nullable
    public String morada;

    /** Raio da zona de aviso (geofence), em metros. */
    public int raioMetros;

    public long criadoEm;
}
