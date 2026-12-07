package itch.tpw.service;

import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import itch.tpw.repository.NotificacionRepository;

/**
 * Manda el correo de una notificacion YA GUARDADA sin hacer esperar a quien la pidio.
 * Va en su propia clase porque @Async solo funciona cuando se llama desde otro bean.
 * Al terminar, actualiza correoEnviado (true si salio, false si fallo).
 */
@Service
public class CorreoEnSegundoPlano {

    private final EmailService emailService;
    private final NotificacionRepository notificacionRepository;

    public CorreoEnSegundoPlano(EmailService emailService, NotificacionRepository notificacionRepository) {
        this.emailService = emailService;
        this.notificacionRepository = notificacionRepository;
    }

    @Async
    public void enviar(Long notificacionId, String destino, String titulo, String mensaje) {
        boolean enviado = emailService.enviarCorreo(destino, titulo, mensaje);
        try {
            notificacionRepository.actualizarCorreoEnviado(notificacionId, enviado);
        } catch (Exception e) {
            System.err.println(">>> No se pudo actualizar correoEnviado de la notificacion "
                    + notificacionId + ": " + e.getMessage());
        }
    }
}
