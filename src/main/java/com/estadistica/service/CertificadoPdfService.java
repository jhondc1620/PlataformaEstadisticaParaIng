
package com.estadistica.service;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.format.DateTimeFormatter;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.springframework.stereotype.Service;

import com.estadistica.model.Certificado;

@Service
public class CertificadoPdfService {

    private final PDType1Font fuenteTitulo =
            new PDType1Font(Standard14Fonts.FontName.TIMES_BOLD);

    private final PDType1Font fuenteNormal =
            new PDType1Font(Standard14Fonts.FontName.HELVETICA);

    private final PDType1Font fuenteNegrita =
            new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD);

    // Colores del certificado.
    private static final Color AZUL = new Color(35, 79, 145);
    private static final Color DORADO = new Color(190, 160, 95);
    private static final Color GRIS = new Color(80, 80, 80);
    private static final Color GRIS_CLARO = new Color(110, 110, 110);
    private static final Color BLANCO = Color.WHITE;

    public byte[] generarCertificado(Certificado certificado)
            throws IOException {

        try (PDDocument documento = new PDDocument();
             ByteArrayOutputStream salida = new ByteArrayOutputStream()) {

            // Página horizontal.
            PDPage pagina = new PDPage(new PDRectangle(842, 595));
            documento.addPage(pagina);

            try (PDPageContentStream contenido =
                    new PDPageContentStream(documento, pagina)) {

                float ancho = pagina.getMediaBox().getWidth();

                // Fondo blanco.
                contenido.setNonStrokingColor(BLANCO);
                contenido.addRect(0, 0, 842, 595);
                contenido.fill();

                // Borde exterior azul.
                contenido.setStrokingColor(AZUL);
                contenido.setLineWidth(5);
                contenido.addRect(25, 25, 792, 545);
                contenido.stroke();

                // Borde interior dorado.
                contenido.setStrokingColor(DORADO);
                contenido.setLineWidth(1.5f);
                contenido.addRect(36, 36, 770, 523);
                contenido.stroke();

                // Encabezado.
                escribirCentrado(
                        contenido,
                        "ESTADISTICA PARA INGENIEROS",
                        fuenteNegrita,
                        16,
                        495,
                        ancho,
                        AZUL
                );

                escribirCentrado(
                        contenido,
                        "CERTIFICADO DE FINALIZACION",
                        fuenteTitulo,
                        32,
                        435,
                        ancho,
                        AZUL
                );

                escribirCentrado(
                        contenido,
                        "Se otorga el presente certificado a:",
                        fuenteNormal,
                        16,
                        380,
                        ancho,
                        GRIS
                );

                // Nombre del estudiante.
                escribirCentrado(
                        contenido,
                        certificado.getEstudianteNombre(),
                        fuenteTitulo,
                        28,
                        325,
                        ancho,
                        AZUL
                );

                // Línea decorativa.
                contenido.setStrokingColor(DORADO);
                contenido.setLineWidth(1.5f);
                contenido.moveTo(180, 305);
                contenido.lineTo(662, 305);
                contenido.stroke();

                escribirCentrado(
                        contenido,
                        "Por haber completado satisfactoriamente el curso:",
                        fuenteNormal,
                        14,
                        270,
                        ancho,
                        GRIS
                );

                escribirCentrado(
                        contenido,
                        certificado.getNombreCurso(),
                        fuenteNegrita,
                        20,
                        235,
                        ancho,
                        AZUL
                );

                escribirCentrado(
                        contenido,
                        "Con una finalizacion del "
                                + certificado.getPorcentajeFinal() + "%.",
                        fuenteNormal,
                        14,
                        205,
                        ancho,
                        GRIS
                );

                // Información del grupo y docente.
                String grupo = "Grupo: "
                        + certificado.getCodigoGrupo();

                String docente = "Docente: "
                        + certificado.getDocenteNombre();

                escribirCentrado(
                        contenido,
                        grupo,
                        fuenteNegrita,
                        12,
                        155,
                        ancho,
                        GRIS
                );

                escribirCentrado(
                        contenido,
                        docente,
                        fuenteNegrita,
                        12,
                        130,
                        ancho,
                        GRIS
                );

                // Fecha de emisión.
                String fecha = certificado.getFechaEmision() != null
                        ? certificado.getFechaEmision().format(
                                DateTimeFormatter.ofPattern(
                                        "dd/MM/yyyy HH:mm"
                                ))
                        : "No disponible";

                escribirCentrado(
                        contenido,
                        "Fecha de emision: " + fecha,
                        fuenteNormal,
                        11,
                        90,
                        ancho,
                        GRIS_CLARO
                );

                // Código de verificación.
                escribirCentrado(
                        contenido,
                        "Codigo de verificacion: "
                                + certificado.getId(),
                        fuenteNormal,
                        9,
                        60,
                        ancho,
                        GRIS_CLARO
                );
            }

            documento.save(salida);
            return salida.toByteArray();
        }
    }

    private void escribirCentrado(
            PDPageContentStream contenido,
            String texto,
            PDType1Font fuente,
            float tamano,
            float posicionY,
            float anchoPagina,
            Color color) throws IOException {

        if (texto == null) {
            texto = "";
        }

        // Adaptar caracteres para las fuentes estándar de PDFBox.
        texto = texto.replace("á", "a")
                .replace("é", "e")
                .replace("í", "i")
                .replace("ó", "o")
                .replace("ú", "u")
                .replace("Á", "A")
                .replace("É", "E")
                .replace("Í", "I")
                .replace("Ó", "O")
                .replace("Ú", "U")
                .replace("ñ", "n")
                .replace("Ñ", "N");

        float anchoTexto =
                fuente.getStringWidth(texto) / 1000 * tamano;

        float posicionX = (anchoPagina - anchoTexto) / 2;

        contenido.beginText();
        contenido.setFont(fuente, tamano);
        contenido.setNonStrokingColor(color);
        contenido.newLineAtOffset(posicionX, posicionY);
        contenido.showText(texto);
        contenido.endText();
    }
}
