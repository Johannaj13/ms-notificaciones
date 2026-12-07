package itch.tpw.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.stereotype.Repository;

import itch.tpw.entity.Notificacion;

@Repository
public interface NotificacionRepository extends JpaRepository<Notificacion, Long> {
    List<Notificacion> findByUsuarioId(Long usuarioId);
    List<Notificacion> findByUsuarioIdOrderByFechaEnvioDesc(Long usuarioId);
    List<Notificacion> findByUsuarioIdAndLeido(Long usuarioId, Boolean leido);

    /** Solo cambia correoEnviado (no pisa "leido" si el usuario la marco mientras salia el correo). */
    @Modifying
    @Transactional
    @Query("update Notificacion n set n.correoEnviado = :enviado where n.id = :id")
    int actualizarCorreoEnviado(@Param("id") Long id, @Param("enviado") Boolean enviado);
}