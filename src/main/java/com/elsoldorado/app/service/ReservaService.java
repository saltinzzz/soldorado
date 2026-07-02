package com.elsoldorado.app.service;

import com.elsoldorado.app.model.EstadoReserva;
import com.elsoldorado.app.model.Mesa;
import com.elsoldorado.app.model.Reserva;
import com.elsoldorado.app.repository.MesaRepository;
import com.elsoldorado.app.repository.ReservaRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

@Service
@SuppressWarnings("null")
public class ReservaService {
    private final ReservaRepository reservaRepository;
    private final MesaRepository mesaRepository;

    public ReservaService(ReservaRepository reservaRepository, MesaRepository mesaRepository) {
        this.reservaRepository = reservaRepository;
        this.mesaRepository = mesaRepository;
    }

    public List<Reserva> listarReservas() { return reservaRepository.findAll(); }
    public Reserva buscarPorId(Long id) { return reservaRepository.findById(id).orElse(null); }
    public List<Reserva> buscarProximas(LocalDate desde) { return reservaRepository.buscarProximas(desde); }
    public List<Reserva> buscarProximasPorCliente(LocalDate desde, String cliente) { return reservaRepository.buscarProximasPorCliente(desde, cliente); }
    public List<Reserva> buscarPorCliente(String cliente) { return reservaRepository.buscarPorCliente(cliente); }

    public Reserva registrarReserva(Reserva reserva) {
        validarReserva(reserva);
        if (reserva.getEstado() == null) reserva.setEstado(EstadoReserva.PENDIENTE);
        validarReservaDuplicadaDelCliente(reserva);
        asignarMesaSiCorresponde(reserva, null);
        validarMesaNoOcupada(reserva, null);
        return reservaRepository.save(reserva);
    }

    public Reserva cambiarEstado(Long id, EstadoReserva nuevoEstado) {
        Reserva reserva = reservaRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Reserva no encontrada"));
        reserva.setEstado(nuevoEstado);
        return reservaRepository.save(reserva);
    }

    public Reserva actualizarReserva(Long id, Reserva reservaActualizada) {
        Reserva reservaExistente = reservaRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Reserva no encontrada"));
        validarReserva(reservaActualizada);

        reservaExistente.setNombreCliente(reservaActualizada.getNombreCliente());
        reservaExistente.setTelefono(reservaActualizada.getTelefono());
        reservaExistente.setFecha(reservaActualizada.getFecha());
        reservaExistente.setHora(reservaActualizada.getHora());
        reservaExistente.setCantidadPersonas(reservaActualizada.getCantidadPersonas());
        reservaExistente.setObservacion(reservaActualizada.getObservacion());
        reservaExistente.setEstado(reservaActualizada.getEstado() == null ? reservaExistente.getEstado() : reservaActualizada.getEstado());
        reservaExistente.setMesa(reservaActualizada.getMesa());

        asignarMesaSiCorresponde(reservaExistente, id);
        validarMesaNoOcupada(reservaExistente, id);
        return reservaRepository.save(reservaExistente);
    }

    public void eliminarReserva(Long id) {
        Reserva reserva = reservaRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Reserva no encontrada"));
        reservaRepository.delete(reserva);
    }

    private void validarReserva(Reserva reserva) {
        if (reserva.getNombreCliente() == null || reserva.getNombreCliente().isBlank()) throw new RuntimeException("El nombre del cliente es obligatorio");
        if (reserva.getTelefono() == null || reserva.getTelefono().isBlank()) throw new RuntimeException("El teléfono es obligatorio");
        if (reserva.getFecha() == null || reserva.getFecha().isBefore(LocalDate.now())) throw new RuntimeException("La fecha de reserva no es válida");
        if (reserva.getHora() == null) throw new RuntimeException("La hora de reserva es obligatoria");
        LocalTime apertura = LocalTime.of(12, 0);
        LocalTime cierre = LocalTime.of(22, 0);
        if (reserva.getHora().isBefore(apertura) || reserva.getHora().isAfter(cierre)) throw new RuntimeException("La hora está fuera del horario de atención. Horario válido: 12:00 a 22:00.");
        if (reserva.getCantidadPersonas() <= 0) throw new RuntimeException("La cantidad de personas debe ser mayor que cero");
    }

    private void validarReservaDuplicadaDelCliente(Reserva reserva) {
        boolean existe = reservaRepository.existeReservaActivaDelCliente(
                reserva.getNombreCliente(), reserva.getTelefono(), reserva.getFecha(), reserva.getHora());
        if (existe) {
            throw new RuntimeException("Ya existe una reserva activa para este cliente, teléfono, fecha y hora. Solución: consulta tus reservas existentes o elige otro horario.");
        }
    }

    private void asignarMesaSiCorresponde(Reserva reserva, Long idActualizacion) {
        if (reserva.getMesa() != null && reserva.getMesa().getId() != null) {
            Mesa mesa = mesaRepository.findById(reserva.getMesa().getId())
                    .orElseThrow(() -> new RuntimeException("La mesa indicada no existe. Solución: consulta GET /mesas/disponibles y usa una mesa válida."));
            if (!mesa.isDisponible()) {
                throw new RuntimeException("La mesa indicada no está disponible. Solución: elige una mesa disponible desde GET /mesas/disponibles.");
            }
            if (mesa.getCapacidad() < reserva.getCantidadPersonas()) {
                throw new RuntimeException("La mesa indicada no tiene capacidad suficiente. Solución: elige una mesa con capacidad mayor o igual a la cantidad de personas.");
            }
            reserva.setMesa(mesa);
            return;
        }

        List<Mesa> candidatas = mesaRepository.buscarDisponiblesPorCapacidad(reserva.getCantidadPersonas());
        for (Mesa mesa : candidatas) {
            boolean ocupada = reservaRepository.existeReservaActivaPorMesaFechaHora(mesa.getId(), reserva.getFecha(), reserva.getHora());
            if (!ocupada) {
                reserva.setMesa(mesa);
                return;
            }
        }

        throw new RuntimeException("No hay mesas disponibles para " + reserva.getCantidadPersonas() + " personas en la fecha y hora indicadas. Solución: elige otra hora, reduce la cantidad de personas o registra una nueva mesa disponible.");
    }

    private void validarMesaNoOcupada(Reserva reserva, Long idActualizacion) {
        if (reserva.getMesa() == null || reserva.getMesa().getId() == null) {
            throw new RuntimeException("La reserva no tiene mesa asignada. Solución: verifica que existan mesas disponibles con capacidad suficiente.");
        }

        boolean ocupada = idActualizacion == null
                ? reservaRepository.existeReservaActivaPorMesaFechaHora(reserva.getMesa().getId(), reserva.getFecha(), reserva.getHora())
                : reservaRepository.existeReservaActivaPorMesaFechaHoraExcluyendoId(reserva.getMesa().getId(), reserva.getFecha(), reserva.getHora(), idActualizacion);
        if (ocupada) {
            throw new RuntimeException("La mesa ya tiene una reserva activa en esa fecha y hora. Solución: elige otra hora o deja que el sistema asigne otra mesa disponible.");
        }
    }
}
