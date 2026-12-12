package pt.ubi.pdm.maoamiga.data.model;

import androidx.room.Embedded;

import pt.ubi.pdm.maoamiga.data.entity.Registo;

/**
 * Linha do histórico: o registo e o título do lembrete a que pertence (resultado de um JOIN).
 */
public class RegistoComTitulo {

    @Embedded
    public Registo registo;

    public String titulo;
}
