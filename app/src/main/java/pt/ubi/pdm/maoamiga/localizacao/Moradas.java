package pt.ubi.pdm.maoamiga.localizacao;

import android.content.Context;
import android.location.Address;
import android.location.Geocoder;

import androidx.annotation.Nullable;

import pt.ubi.pdm.maoamiga.util.Resposta;
import pt.ubi.pdm.maoamiga.util.SegundoPlano;

import java.io.IOException;
import java.util.List;
import java.util.Locale;

/**
 * Converte entre nomes de ruas e pontos no mapa com o Geocoder do Android (não precisa de chave).
 * Precisa de internet: sem rede, ou se o telemóvel não tiver o serviço, devolve null e quem chama
 * mostra uma mensagem; nunca lança exceções para a interface.
 */
public final class Moradas {

    private static final Locale PORTUGUES = new Locale("pt", "PT");

    /** Resultado de uma pesquisa: o ponto encontrado e o nome legível da rua. */
    public static final class Resultado {
        public final double latitude;
        public final double longitude;
        public final String morada;

        Resultado(double latitude, double longitude, String morada) {
            this.latitude = latitude;
            this.longitude = longitude;
            this.morada = morada;
        }
    }

    private Moradas() {
    }

    public static boolean disponivel() {
        return Geocoder.isPresent();
    }

    /** Procura uma rua escrita pelo utilizador. O callback recebe null se não encontrar. */
    public static void procurar(Context context, String texto, Resposta<Resultado> resposta) {
        Context app = context.getApplicationContext();
        SegundoPlano.executar(() -> {
            Address endereco = primeiro(pesquisarNome(app, texto));
            return endereco == null ? null
                    : new Resultado(endereco.getLatitude(), endereco.getLongitude(), descrever(endereco));
        }, resposta);
    }

    /** Descobre o nome da rua de um ponto do mapa. O callback recebe null se não conseguir. */
    public static void nomeDaRua(Context context, double latitude, double longitude, Resposta<String> resposta) {
        Context app = context.getApplicationContext();
        SegundoPlano.executar(() -> {
            Address endereco = primeiro(pesquisarPonto(app, latitude, longitude));
            return endereco == null ? null : descrever(endereco);
        }, resposta);
    }

    // As versões síncronas estão marcadas como obsoletas a partir do Android 13, mas continuam a
    // funcionar e são as únicas disponíveis no minSdk 29. Correm sempre fora da thread principal.
    @SuppressWarnings("deprecation")
    @Nullable
    private static List<Address> pesquisarNome(Context context, String texto) {
        if (!disponivel()) {
            return null;
        }
        try {
            return new Geocoder(context, PORTUGUES).getFromLocationName(texto, 1);
        } catch (IOException | IllegalArgumentException e) {
            return null;
        }
    }

    @SuppressWarnings("deprecation")
    @Nullable
    private static List<Address> pesquisarPonto(Context context, double latitude, double longitude) {
        if (!disponivel()) {
            return null;
        }
        try {
            return new Geocoder(context, PORTUGUES).getFromLocation(latitude, longitude, 1);
        } catch (IOException | IllegalArgumentException e) {
            return null;
        }
    }

    @Nullable
    private static Address primeiro(@Nullable List<Address> enderecos) {
        return enderecos == null || enderecos.isEmpty() ? null : enderecos.get(0);
    }

    /** "Rua X 12, Covilhã" — mais curto do que a linha completa, que inclui código postal e país. */
    private static String descrever(Address endereco) {
        StringBuilder texto = new StringBuilder();
        if (endereco.getThoroughfare() != null) {
            texto.append(endereco.getThoroughfare());
            if (endereco.getSubThoroughfare() != null) {
                texto.append(' ').append(endereco.getSubThoroughfare());
            }
        } else if (endereco.getFeatureName() != null) {
            texto.append(endereco.getFeatureName());
        }
        if (endereco.getLocality() != null) {
            if (texto.length() > 0) {
                texto.append(", ");
            }
            texto.append(endereco.getLocality());
        }
        if (texto.length() == 0 && endereco.getMaxAddressLineIndex() >= 0) {
            texto.append(endereco.getAddressLine(0));
        }
        return texto.toString();
    }
}
