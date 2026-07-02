package com.elsoldorado.app.repository;

import com.elsoldorado.app.model.EstadoReserva;
import com.elsoldorado.app.model.Reserva;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

@Repository
public interface ReservaRepository extends JpaRepository<Reserva, Long> {
    List<Reserva> findByEstado(EstadoReserva estado);
    List<Reserva> findByFecha(LocalDate fecha);

    boolean existsByMesaIdAndFechaAndHora(Long mesaId, LocalDate fecha, LocalTime hora);

    @Query("SELECT CASE WHEN COUNT(r) > 0 THEN true ELSE false END " +
           "FROM Reserva r " +
           "WHERE r.mesa.id = :mesaId " +
           "AND r.fecha = :fecha " +
           "AND r.hora = :hora " +
           "AND r.estado <> com.elsoldorado.app.model.EstadoReserva.CANCELADA")
    boolean existeReservaActivaPorMesaFechaHora(@Param("mesaId") Long mesaId,
                                                @Param("fecha") LocalDate fecha,
                                                @Param("hora") LocalTime hora);

    @Query("SELECT CASE WHEN COUNT(r) > 0 THEN true ELSE false END " +
           "FROM Reserva r " +
           "WHERE r.mesa.id = :mesaId " +
           "AND r.fecha = :fecha " +
           "AND r.hora = :hora " +
           "AND r.estado <> com.elsoldorado.app.model.EstadoReserva.CANCELADA " +
           "AND r.id <> :reservaId")
    boolean existeReservaActivaPorMesaFechaHoraExcluyendoId(@Param("mesaId") Long mesaId,
                                                            @Param("fecha") LocalDate fecha,
                                                            @Param("hora") LocalTime hora,
                                                            @Param("reservaId") Long reservaId);

    @Query("SELECT CASE WHEN COUNT(r) > 0 THEN true ELSE false END " +
           "FROM Reserva r " +
           "WHERE LOWER(r.nombreCliente) = LOWER(:nombreCliente) " +
           "AND r.telefono = :telefono " +
           "AND r.fecha = :fecha " +
           "AND r.hora = :hora " +
           "AND r.estado <> com.elsoldorado.app.model.EstadoReserva.CANCELADA")
    boolean existeReservaActivaDelCliente(@Param("nombreCliente") String nombreCliente,
                                           @Param("telefono") String telefono,
                                           @Param("fecha") LocalDate fecha,
                                           @Param("hora") LocalTime hora);

    @Query("SELECT r FROM Reserva r WHERE r.fecha >= :desde ORDER BY r.fecha, r.hora")
    List<Reserva> buscarProximas(@Param("desde") LocalDate desde);

    @Query("SELECT r FROM Reserva r WHERE r.fecha >= :desde AND LOWER(r.nombreCliente) = LOWER(:cliente) ORDER BY r.fecha, r.hora")
    List<Reserva> buscarProximasPorCliente(@Param("desde") LocalDate desde, @Param("cliente") String cliente);

    @Query("SELECT r FROM Reserva r WHERE LOWER(r.nombreCliente) LIKE LOWER(CONCAT('%', :cliente, '%')) ORDER BY r.fecha, r.hora")
    List<Reserva> buscarPorCliente(@Param("cliente") String cliente);
}
