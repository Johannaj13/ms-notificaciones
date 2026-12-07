package itch.tpw.service;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import itch.tpw.client.EventoClient;
import itch.tpw.client.UsuarioClient;
import itch.tpw.dto.EventoResponseDto;
import itch.tpw.entity.Notificacion;
import itch.tpw.repository.NotificacionRepository;

@Service
public class NotificacionService {

    private static final ZoneId ZONA = ZoneId.of("America/Mexico_City");

    private final NotificacionRepository notificacionRepository;
    private final EmailService emailService;
    private final UsuarioClient usuarioClient;
    private final EventoClient eventoClient;
    private final CorreoEnSegundoPlano correoEnSegundoPlano;

    public NotificacionService(
            NotificacionRepository notificacionRepository,
            EmailService emailService,
            UsuarioClient usuarioClient,
            EventoClient eventoClient,
            CorreoEnSegundoPlano correoEnSegundoPlano) {
        this.notificacionRepository = notificacionRepository;
        this.emailService = emailService;
        this.usuarioClient = usuarioClient;
        this.eventoClient = eventoClient;
        this.correoEnSegundoPlano = correoEnSegundoPlano;
    }

    public Notificacion crearNotificacion(Notificacion notificacion, String token) {
        if (notificacion == null || notificacion.getUsuarioId() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Falta usuarioId.");
        }
        notificacion.setId(null); // evita sobrescribir una notificacion existente
        notificacion.setTipoNotificacion(notificacion.getTipoNotificacion() != null
                ? notificacion.getTipoNotificacion().trim().toUpperCase()
                : "EMAIL");
        notificacion.setFechaEnvio(LocalDateTime.now(ZONA));

        if (notificacion.getLeido() == null) {
            notificacion.setLeido(false);
        }

        UsuarioClient.UsuarioResponse usuario = null;
        String correoDestino = notificacion.getEmailDestino();

        if (correoDestino == null || correoDestino.isBlank()) {
            try {
                usuario = usuarioClient.obtenerUsuario(notificacion.getUsuarioId(), token);
                if (usuario != null && usuario.getEmail() != null && !usuario.getEmail().isBlank()) {
                    correoDestino = usuario.getEmail();
                }
            } catch (Exception e) {
                System.err.println(">>> Error al obtener usuario desde ms-usuarios: " + e.getMessage());
            }
        }

        String nombreUsuario = (usuario != null && usuario.getNombre() != null)
                ? usuario.getNombre()
                : "Usuario";

        if (usuario != null && "INACTIVO".equalsIgnoreCase(usuario.getEstado())) {
            System.err.println(">>> Aviso: El usuario ID " + notificacion.getUsuarioId() + " está INACTIVO en ms-usuarios.");
        }

        // Solo las de tipo INSCRIPCION llevan el texto automatico. Antes bastaba con traer eventoId,
        // y los avisos de cancelar/reprogramar (tipo EMAIL + eventoId) llegaban como "Confirmacion de Inscripcion".
        if ("INSCRIPCION".equalsIgnoreCase(notificacion.getTipoNotificacion())) {
            String nombreEvento = "Evento ITCH";

            if (notificacion.getEventoId() != null) {
                try {
                    EventoResponseDto evento = eventoClient.obtenerEvento(notificacion.getEventoId(), token);
                    if (evento != null && evento.getTitulo() != null && !evento.getTitulo().isBlank()) {
                        nombreEvento = evento.getTitulo();
                    } else {
                        nombreEvento = "Evento #" + notificacion.getEventoId();
                    }
                } catch (Exception e) {
                    System.err.println(">>> Error al obtener evento desde ms-eventos: " + e.getMessage());
                    nombreEvento = "Evento #" + notificacion.getEventoId();
                }
            }

            notificacion.setTitulo("Confirmación de Inscripción - " + nombreEvento);
            notificacion.setMensaje("Hola " + nombreUsuario + ",\n\n"
                    + "Te has inscrito exitosamente al evento \"" + nombreEvento + "\".\n"
                    + "Recuerda presentarte puntualmente y tener a la mano tu código de acceso.\n\n"
                    + "Saludos,\nComité Organizador EventoITCH");
        }

        if (notificacion.getTitulo() == null || notificacion.getTitulo().isBlank()
                || notificacion.getMensaje() == null || notificacion.getMensaje().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Faltan titulo y mensaje (solo son automaticos en notificaciones de INSCRIPCION).");
        }

        // Todas las notificaciones (EMAIL, INSCRIPCION y SISTEMA) se guardan para verse en el sistema
        // Y ADEMAS se mandan por correo. Antes SISTEMA no mandaba correo y por eso los codigos de
        // verificacion solo se veian dentro de la pagina, donde el usuario sin verificar no puede entrar.
        // correoEnviado le dice al front si el aviso tambien salio por correo (true) o solo esta en el sistema (false).
        notificacion.setCorreoEnviado(false);

        if (correoDestino == null || correoDestino.isBlank()) {
            System.err.println(">>> Aviso: no se mando correo porque no se encontro el email del usuario ID "
                    + notificacion.getUsuarioId() + " (manda emailDestino en la peticion o revisa ms-usuarios).");
            return notificacionRepository.save(notificacion);
        }

        // Avisos de un evento (cancelar, reprogramar, inscripcion): se guardan y se responde AL INSTANTE;
        // el correo sale en segundo plano. Antes Gmail tardaba varios segundos por persona, ms-eventos se
        // cansaba de esperar y el front decia "No se pudo avisar a los inscritos" aunque si llegaba.
        // correoEnviado queda en false y se cambia a true cuando el correo sale.
        // Los demas (codigos, seguridad, bienvenida) siguen esperando el correo, porque quien los pide
        // puede revisar correoEnviado en la respuesta.
        if (notificacion.getEventoId() != null) {
            Notificacion guardada = notificacionRepository.save(notificacion);
            correoEnSegundoPlano.enviar(guardada.getId(), correoDestino, guardada.getTitulo(), guardada.getMensaje());
            return guardada;
        }

        notificacion.setCorreoEnviado(
                emailService.enviarCorreo(correoDestino, notificacion.getTitulo(), notificacion.getMensaje()));
        return notificacionRepository.save(notificacion);
    }

    public List<Notificacion> obtenerNotificacionesPorUsuario(Long usuarioId) {
        return notificacionRepository.findByUsuarioIdOrderByFechaEnvioDesc(usuarioId);
    }

    public Notificacion obtenerNotificacionPorId(Long id) {
        return notificacionRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Notificación no encontrada con id: " + id));
    }

    public Notificacion marcarComoLeida(Long id) {
        Notificacion notificacion = obtenerNotificacionPorId(id);
        notificacion.setLeido(true);
        return notificacionRepository.save(notificacion);
    }
}