package itch.tpw.controller;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import itch.tpw.config.UsuarioAutenticado;
import itch.tpw.entity.Notificacion;
import itch.tpw.service.NotificacionService;
import jakarta.servlet.http.HttpServletRequest;

@RestController
@RequestMapping({"/api/v1/notificaciones", "/api/notificaciones"})
public class NotificacionController {

    private final NotificacionService notificacionService;

    public NotificacionController(NotificacionService notificacionService) {
        this.notificacionService = notificacionService;
    }

    @PostMapping
    public ResponseEntity<Notificacion> enviarNotificacion(
            @RequestHeader(value = "Authorization", required = false) String token,
            @RequestBody Notificacion notificacion) {

        Notificacion nuevaNotificacion = notificacionService.crearNotificacion(notificacion, token);
        return ResponseEntity.status(HttpStatus.CREATED).body(nuevaNotificacion);
    }

    @GetMapping("/usuario/{usuarioId}")
    public ResponseEntity<?> listarPorUsuario(
            @PathVariable Long usuarioId,
            @AuthenticationPrincipal UsuarioAutenticado yo,
            HttpServletRequest req) {
        /* TEMPORAL: desactivado para pruebas sin token
        if (yo == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of(
                    "timestamp", LocalDateTime.now(ZoneId.of("America/Mexico_City")).withNano(0).toString(),
                    "status", 401,
                    "error", "NO_AUTENTICADO",
                    "message", "Falta el token de autenticacion",
                    "path", req.getRequestURI(),
                    "detalles", List.of()
            ));
        }
        if (!yo.esDuenoOAdmin(usuarioId)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of(
                    "timestamp", LocalDateTime.now(ZoneId.of("America/Mexico_City")).withNano(0).toString(),
                    "status", 403,
                    "error", "SIN_PERMISO",
                    "message", "Solo puedes consultar tus propias notificaciones",
                    "path", req.getRequestURI(),
                    "detalles", List.of()
            ));
        }
        */
        List<Notificacion> lista = notificacionService.obtenerNotificacionesPorUsuario(usuarioId);
        return ResponseEntity.ok(lista);
    }

    @PatchMapping("/{id}/leer")
    public ResponseEntity<?> marcarComoLeida(
            @PathVariable Long id,
            @AuthenticationPrincipal UsuarioAutenticado yo,
            HttpServletRequest req) {
        /* TEMPORAL: desactivado para pruebas sin token
        if (yo == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of(
                    "timestamp", LocalDateTime.now(ZoneId.of("America/Mexico_City")).withNano(0).toString(),
                    "status", 401,
                    "error", "NO_AUTENTICADO",
                    "message", "Falta el token de autenticacion",
                    "path", req.getRequestURI(),
                    "detalles", List.of()
            ));
        }
        */
        try {
            Notificacion existente = notificacionService.obtenerNotificacionPorId(id);
            /* TEMPORAL: desactivado para pruebas sin token
            if (!yo.esDuenoOAdmin(existente.getUsuarioId())) {
                return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of(
                        "timestamp", LocalDateTime.now(ZoneId.of("America/Mexico_City")).withNano(0).toString(),
                        "status", 403,
                        "error", "SIN_PERMISO",
                        "message", "Solo puedes marcar como leidas tus propias notificaciones",
                        "path", req.getRequestURI(),
                        "detalles", List.of()
                ));
            }
            */
            Notificacion actualizada = notificacionService.marcarComoLeida(id);
            return ResponseEntity.ok(actualizada);
        } catch (RuntimeException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of(
                    "timestamp", LocalDateTime.now(ZoneId.of("America/Mexico_City")).withNano(0).toString(),
                    "status", 404,
                    "error", "NO_ENCONTRADO",
                    "message", e.getMessage(),
                    "path", req.getRequestURI(),
                    "detalles", List.of()
            ));
        }
    }
}