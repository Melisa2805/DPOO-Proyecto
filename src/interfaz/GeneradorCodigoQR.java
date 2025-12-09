package interfaz;

import java.awt.image.BufferedImage;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.WriterException;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;

/**
 * Utilidad para generar códigos QR como BufferedImage.
 * REQUIERE la librería ZXing en el classpath.
 */
public class GeneradorCodigoQR {

    private GeneradorCodigoQR() {
        // Utilidad estática
    }

    public static BufferedImage generarQR(String texto, int ancho, int alto) throws WriterException {
        QRCodeWriter qrWriter = new QRCodeWriter();
        BitMatrix bitMatrix = qrWriter.encode(texto, BarcodeFormat.QR_CODE, ancho, alto);

        BufferedImage imagen = new BufferedImage(ancho, alto, BufferedImage.TYPE_INT_RGB);
        for (int x = 0; x < ancho; x = x + 1) {
            for (int y = 0; y < alto; y = y + 1) {
                int color = bitMatrix.get(x, y) ? 0x000000 : 0xFFFFFF;
                imagen.setRGB(x, y, color);
            }
        }
        return imagen;
    }
}
