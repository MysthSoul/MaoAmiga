package pt.ubi.pdm.maoamiga;

import android.app.Application;

import pt.ubi.pdm.maoamiga.alarmes.Notificacoes;
import pt.ubi.pdm.maoamiga.ui.comum.Mapa;
import pt.ubi.pdm.maoamiga.util.Tema;

/**
 * Classe Application: corre uma vez quando a app arranca.
 */
public class MaoAmigaApp extends Application {

    @Override
    public void onCreate() {
        super.onCreate();
        Tema.aplicar(this);
        Notificacoes.criarCanais(this);
        Mapa.configurar(this);
    }
}
