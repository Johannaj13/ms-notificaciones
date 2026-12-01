package itch.tpw.service;

import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.util.HtmlUtils;

import jakarta.mail.internet.MimeMessage;

/**
 * Envia correos de dos formas:
 *  - Si existe BREVO_API_KEY: por la API HTTPS de Brevo.
 *  - Si no, y existen MAILJET_API_KEY y MAILJET_SECRET_KEY: por la API HTTPS de Mailjet.
 *  - Si no: por SMTP (Gmail), como en tu PC.
 * Las APIs HTTPS funcionan en Render, Railway, etc., que en sus planes gratis
 * BLOQUEAN los puertos SMTP 25/465/587.
 * Nunca lanza excepcion: devuelve true/false para que la notificacion se guarde igual.
 */
@Service
public class EmailService {

    private static final String BREVO_URL = "https://api.brevo.com/v3/smtp/email";
    private static final String MAILJET_URL = "https://api.mailjet.com/v3.1/send";

    private final JavaMailSender mailSender;
    private final RestClient restClient = RestClient.create();

    @Value("${spring.mail.username:}")
    private String remitenteSmtp;

    @Value("${brevo.api-key:}")
    private String brevoApiKey;

    /** Correo verificado como remitente en Brevo (si no se pone, usa el de SMTP). */
    @Value("${brevo.remitente:}")
    private String brevoRemitente;

    @Value("${mailjet.api-key:}")
    private String mailjetApiKey;

    @Value("${mailjet.secret-key:}")
    private String mailjetSecretKey;

    /** Correo verificado como remitente en Mailjet (si no se pone, usa el de SMTP). */
    @Value("${mailjet.remitente:}")
    private String mailjetRemitente;

    @Value("${correo.nombre-remitente:EventoITCH}")
    private String nombreRemitente;

    public EmailService(JavaMailSender mailSender) {
        this.mailSender = mailSender;
    }

    public boolean enviarCorreo(String destinatario, String asunto, String mensaje) {
        String html = aHtml(mensaje);
        try {
            if (tieneValor(brevoApiKey)) {
                enviarPorBrevo(destinatario, asunto, html);
            } else if (tieneValor(mailjetApiKey) && tieneValor(mailjetSecretKey)) {
                enviarPorMailjet(destinatario, asunto, html);
            } else {
                enviarPorSmtp(destinatario, asunto, html);
            }
            System.out.println(">>> Correo enviado exitosamente a: " + destinatario);
            return true;
        } catch (Exception e) {
            System.err.println(">>> Error enviando correo a " + destinatario + ": " + e.getMessage());
            return false;
        }
    }

    private void enviarPorSmtp(String destinatario, String asunto, String html) throws Exception {
        MimeMessage mimeMessage = mailSender.createMimeMessage();
        MimeMessageHelper helper = new MimeMessageHelper(mimeMessage, "utf-8");
        helper.setFrom(remitenteSmtp, nombreRemitente);
        helper.setTo(destinatario);
        helper.setSubject(asunto);
        helper.setText(html, true);
        mailSender.send(mimeMessage);
    }

    private void enviarPorBrevo(String destinatario, String asunto, String html) {
        String remitente = (brevoRemitente != null && !brevoRemitente.isBlank()) ? brevoRemitente : remitenteSmtp;
        Map<String, Object> cuerpo = Map.of(
                "sender", Map.of("name", nombreRemitente, "email", remitente),
                "to", List.of(Map.of("email", destinatario)),
                "subject", asunto,
                "htmlContent", html);

        restClient.post()
                .uri(BREVO_URL)
                .header("api-key", brevoApiKey)
                .contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.APPLICATION_JSON)
                .body(cuerpo)
                .retrieve()
                .toBodilessEntity();
    }

    private void enviarPorMailjet(String destinatario, String asunto, String html) {
        String remitente = tieneValor(mailjetRemitente) ? mailjetRemitente : remitenteSmtp;
        Map<String, Object> mensaje = Map.of(
                "From", Map.of("Email", remitente, "Name", nombreRemitente),
                "To", List.of(Map.of("Email", destinatario)),
                "Subject", asunto,
                "HTMLPart", html);

        restClient.post()
                .uri(MAILJET_URL)
                .headers(h -> h.setBasicAuth(mailjetApiKey, mailjetSecretKey))
                .contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.APPLICATION_JSON)
                .body(Map.of("Messages", List.of(mensaje)))
                .retrieve()
                .toBodilessEntity();
    }

    private static boolean tieneValor(String v) {
        return v != null && !v.isBlank();
    }

    /**
     * Los mensajes se escriben como texto con saltos de linea. Si se mandan como HTML tal cual,
     * los saltos se pierden y todo sale en un solo renglon. Aqui se convierten a <br>.
     * Si el mensaje ya trae etiquetas HTML, se deja igual.
     */
    private static String aHtml(String mensaje) {
        if (mensaje == null) {
            return "";
        }
        if (mensaje.matches("(?s).*<(p|br|div|table|h[1-6]|ul|strong|a)\\b.*")) {
            return mensaje;
        }
        return "<div style=\"font-family:Arial,sans-serif;font-size:14px;line-height:1.5\">"
                + HtmlUtils.htmlEscape(mensaje).replace("\n", "<br>")
                + "</div>";
    }
}
