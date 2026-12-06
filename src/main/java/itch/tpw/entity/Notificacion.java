package itch.tpw.entity;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "notificaciones")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Notificacion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "usuario_id", nullable = false)
    private Long usuarioId; 

    @Column(nullable = false)
    private String titulo;

    @Column(columnDefinition = "TEXT", nullable = false)
    private String mensaje;

    @Column(name = "tipo_notificacion", nullable = false)
    private String tipoNotificacion; // "EMAIL", "SISTEMA" o "INSCRIPCION"

    @Column(name = "fecha_envio", nullable = false)
    private LocalDateTime fechaEnvio;

    @Builder.Default
    @Column(nullable = false)
    private Boolean leido = false;

    /** true si tambien salio por correo; false si solo quedo en el sistema (fallo el envio o no hay email). */
    @Column(name = "correo_enviado")
    private Boolean correoEnviado;

    @Transient
    private Long eventoId;

    @Transient
    private String emailDestino;
}