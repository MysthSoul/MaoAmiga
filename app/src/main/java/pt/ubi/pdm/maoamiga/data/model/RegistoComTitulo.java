package pt.ubi.pdm.maoamiga.data.model;

import androidx.room.Embedded;

import pt.ubi.pdm.maoamiga.data.entity.Registo;

/** Uma linha do histórico: o registo mais o título do lembrete (vem de um JOIN). */
public class RegistoComTitulo {

    @Embedded
    public Registo registo;

    public String titulo;
}
