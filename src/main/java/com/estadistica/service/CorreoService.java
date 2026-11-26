
package com.estadistica.service;
import java.io.UnsupportedEncodingException;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

@Service
public class CorreoService {

    private final JavaMailSender mailSender;

    @Value("${app.mail.from}")
    private String correoRemitente;

    @Value("${app.mail.nombre}")
    private String nombrePlataforma;

    public CorreoService(JavaMailSender mailSender) {
        this.mailSender = mailSender;
    }

    /**
     * Envía una invitación al correo del estudiante.
     */
    public void enviarInvitacion(
            String correoDestino,
            String nombreEstudiante,
            String nombreDocente,
            String codigoGrupo
    ) throws MessagingException, UnsupportedEncodingException {

        MimeMessage mensaje = mailSender.createMimeMessage();

        MimeMessageHelper helper =
                new MimeMessageHelper(mensaje, true, "UTF-8");

        helper.setFrom(correoRemitente, nombrePlataforma);
        helper.setTo(correoDestino);

        helper.setSubject(
                "Invitación al grupo " + codigoGrupo
                + " - Estadística para Ingenieros"
        );

        String html = """
            <!DOCTYPE html>
            <html lang="es">
            <head>
                <meta charset="UTF-8">
            </head>
            <body style="font-family: Arial, sans-serif;
                         background-color: #f4f6f9;
                         padding: 25px;">

                <div style="max-width: 600px;
                            margin: auto;
                            background: white;
                            padding: 30px;
                            border-radius: 12px;">

                    <h2 style="color: #2563eb;">
                        ¡Tienes una nueva invitación!
                    </h2>

                    <p>Hola, <strong>%s</strong>.</p>

                    <p>
                        El docente <strong>%s</strong> te ha invitado
                        a formar parte del siguiente grupo académico:
                    </p>

                    <div style="background: #eff6ff;
                                padding: 20px;
                                border-radius: 8px;
                                text-align: center;">

                        <p style="margin: 0; color: #64748b;">
                            Código del grupo
                        </p>

                        <h1 style="color: #2563eb; margin: 10px 0;">
                            %s
                        </h1>
                    </div>

                    <p>
                        Para aceptar o rechazar esta invitación,
                        ingresa a tu cuenta en la plataforma y consulta
                        la sección de invitaciones.
                    </p>

                    <p style="color: #64748b; font-size: 13px;">
                        Este correo fue enviado automáticamente por %s.
                    </p>

                </div>
            </body>
            </html>
            """.formatted(
                escaparHtml(nombreEstudiante),
                escaparHtml(nombreDocente),
                escaparHtml(codigoGrupo),
                escaparHtml(nombrePlataforma)
        );

        helper.setText(html, true);

        mailSender.send(mensaje);
    }

    /**
     * Envía un correo sencillo para comprobar la conexión SMTP.
     */
    public void enviarCorreoPrueba(String correoDestino) {

        SimpleMailMessage mensaje = new SimpleMailMessage();

        mensaje.setFrom(correoRemitente);
        mensaje.setTo(correoDestino);
        mensaje.setSubject("Prueba de correo - Plataforma de Estadística");

        mensaje.setText(
            "¡Hola!\n\n"
            + "Este es un correo de prueba de la Plataforma "
            + "de Estadística para Ingenieros.\n\n"
            + "La configuración del servicio de correo está funcionando."
        );

        mailSender.send(mensaje);
    }

    /**
     * Evita insertar caracteres HTML no confiables directamente.
     */
    private String escaparHtml(String texto) {

        if (texto == null) {
            return "";
        }

        return texto
                .replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#39;");
    }
    

public void enviarEnlaceRecuperacion(
        String correoDestino,
        String nombreUsuario,
        String enlace) throws Exception {

    MimeMessage mensaje = mailSender.createMimeMessage();

    MimeMessageHelper helper =
            new MimeMessageHelper(mensaje, true, "UTF-8");

    helper.setFrom(correoRemitente, nombrePlataforma);
    helper.setTo(correoDestino);
    helper.setSubject("Recuperación de contraseña | Estadística para Ingenieros");

    String html = """
        <!DOCTYPE html>
        <html lang="es">
        <head>
            <meta charset="UTF-8">
            <meta name="viewport" content="width=device-width, initial-scale=1.0">
        </head>

        <body style="
            margin:0;
            padding:35px 15px;
            background-color:#f1f5f9;
            font-family:Arial,Helvetica,sans-serif;
            color:#334155;
        ">

            <div style="
                max-width:580px;
                margin:0 auto;
                background:#ffffff;
                border-radius:18px;
                overflow:hidden;
                box-shadow:0 10px 35px rgba(15,23,42,0.08);
                border:1px solid #e2e8f0;
            ">

                <div style="
                    background:#153b70;
                    padding:30px 25px;
                    text-align:center;
                ">
                    <div style="
                        display:inline-block;
                        width:48px;
                        height:48px;
                        line-height:48px;
                        background:rgba(255,255,255,0.15);
                        border-radius:14px;
                        color:white;
                        font-size:27px;
                        font-weight:bold;
                    ">
                        ∑
                    </div>

                    <h1 style="
                        color:#ffffff;
                        font-size:21px;
                        margin:15px 0 5px;
                    ">
                        Estadística para Ingenieros
                    </h1>

                    <p style="
                        color:#dbeafe;
                        font-size:13px;
                        margin:0;
                    ">
                        Plataforma educativa
                    </p>
                </div>

                <div style="padding:35px 30px;">

                    <h2 style="
                        color:#153b70;
                        font-size:23px;
                        margin-top:0;
                    ">
                        Restablecimiento de contraseña
                    </h2>

                    <p style="font-size:15px;line-height:1.7;">
                        Hola, <strong>%s</strong>.
                    </p>

                    <p style="font-size:15px;line-height:1.7;color:#475569;">
                        Recibimos una solicitud para restablecer la contraseña
                        de tu cuenta en nuestra plataforma.
                    </p>

                    <p style="font-size:15px;line-height:1.7;color:#475569;">
                        Si deseas continuar, haz clic en el siguiente botón
                        para crear una nueva contraseña:
                    </p>

                    <div style="text-align:center;margin:32px 0;">
                        <a href="%s"
                           style="
                               display:inline-block;
                               background:#2563eb;
                               color:#ffffff;
                               padding:15px 30px;
                               border-radius:9px;
                               text-decoration:none;
                               font-size:15px;
                               font-weight:bold;
                           ">
                            Restablecer mi contraseña
                        </a>
                    </div>

                    <div style="
                        background:#eff6ff;
                        border-left:4px solid #2563eb;
                        padding:15px;
                        border-radius:7px;
                        margin:25px 0;
                    ">
                        <p style="
                            margin:0;
                            font-size:13px;
                            line-height:1.6;
                            color:#1e40af;
                        ">
                            <strong>Importante:</strong> Este enlace tiene
                            una validez de 15 minutos y solo puede utilizarse
                            una vez.
                        </p>
                    </div>

                    <p style="font-size:14px;line-height:1.7;color:#475569;">
                        <strong>¿No solicitaste recuperar tu contraseña?</strong>
                        No te preocupes. Haz caso omiso de este mensaje.
                        No hagas clic en el enlace y tu contraseña actual
                        permanecerá sin cambios.
                    </p>

                    <p style="font-size:13px;color:#64748b;line-height:1.6;">
                        Por seguridad, nunca compartas este enlace con otras
                        personas.
                    </p>

                    <hr style="
                        border:0;
                        border-top:1px solid #e2e8f0;
                        margin:28px 0 20px;
                    ">

                    <p style="
                        font-size:12px;
                        color:#94a3b8;
                        text-align:center;
                        line-height:1.6;
                        margin-bottom:0;
                    ">
                        Este es un mensaje automático de %s.<br>
                        Por favor, no respondas a este correo.
                    </p>

                </div>
            </div>

        </body>
        </html>
        """.formatted(
            escaparHtml(nombreUsuario),
            enlace,
            escaparHtml(nombrePlataforma)
    );

    helper.setText(html, true);

    mailSender.send(mensaje);
}

}
