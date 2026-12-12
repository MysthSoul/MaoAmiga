package pt.ubi.pdm.maoamiga.ui.comum;

import android.graphics.Bitmap;
import android.graphics.Color;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.WriterException;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;

/**
 * Códigos QR da ligação paciente–cuidador. O QR leva só o código de 6 algarismos com um prefixo,
 * para a app reconhecer os seus próprios QR e ignorar outros.
 */
public final class Qr {

    private static final String PREFIXO = "helpinghand:";

    private Qr() {
    }

    public static String conteudo(String codigo) {
        return PREFIXO + codigo;
    }

    /** Devolve o código lido de um QR desta app, ou null se o QR for de outra coisa. */
    public static String lerCodigo(String conteudo) {
        if (conteudo == null || !conteudo.startsWith(PREFIXO)) {
            return null;
        }
        String codigo = conteudo.substring(PREFIXO.length());
        return codigo.matches("\\d{6}") ? codigo : null;
    }

    /** Desenha o QR num quadrado de "tamanho" píxeis; null se não for possível gerá-lo. */
    public static Bitmap gerar(String codigo, int tamanho) {
        try {
            BitMatrix matriz = new QRCodeWriter().encode(conteudo(codigo), BarcodeFormat.QR_CODE, tamanho, tamanho);
            int[] pixeis = new int[tamanho * tamanho];
            for (int y = 0; y < tamanho; y++) {
                for (int x = 0; x < tamanho; x++) {
                    pixeis[y * tamanho + x] = matriz.get(x, y) ? Color.BLACK : Color.WHITE;
                }
            }
            return Bitmap.createBitmap(pixeis, tamanho, tamanho, Bitmap.Config.ARGB_8888);
        } catch (WriterException | IllegalArgumentException e) {
            return null;
        }
    }
}
