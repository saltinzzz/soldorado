package com.elsoldorado.app.controller;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import com.elsoldorado.app.model.EstadoReserva;
import com.elsoldorado.app.model.Reserva;
import com.elsoldorado.app.security.SecurityUtils;
import com.elsoldorado.app.service.ReservaService;

@RestController
@RequestMapping("/reservas")
public class ReservaController {

    private final ReservaService reservaService;

    public ReservaController(ReservaService reservaService) { this.reservaService = reservaService; }

    @GetMapping
    public List<Reserva> listarReservas(Authentication authentication) {
        if (SecurityUtils.isCliente(authentication)) {
            return reservaService.buscarPorCliente(SecurityUtils.username(authentication));
        }
        return reservaService.listarReservas();
    }

    @GetMapping("/{id}")
    public Reserva obtenerReservaPorId(@PathVariable Long id, Authentication authentication) {
        Reserva reserva = reservaService.buscarPorId(id);
        if (reserva == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Reserva no encontrada. Verifica el id enviado.");
        validarAccesoClienteAReserva(reserva, authentication);
        return reserva;
    }

    @GetMapping("/proximas")
    public List<Reserva> buscarProximas(@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
                                        Authentication authentication) {
        if (SecurityUtils.isCliente(authentication)) {
            return reservaService.buscarProximasPorCliente(desde, SecurityUtils.username(authentication));
        }
        return reservaService.buscarProximas(desde);
    }

    @GetMapping("/buscar")
    public List<Reserva> buscarPorCliente(@RequestParam String cliente, Authentication authentication) {
        if (SecurityUtils.isCliente(authentication)) {
            String username = SecurityUtils.username(authentication);
            if (!username.equalsIgnoreCase(cliente)) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                        "Solo puedes consultar tus propias reservas. Usa el cliente autenticado: " + username);
            }
        }
        return reservaService.buscarPorCliente(cliente);
    }

    @PatchMapping("/{id}/estado")
    public Reserva cambiarEstado(@PathVariable Long id, @RequestBody Map<String, String> body) {
        try {
            EstadoReserva nuevoEstado = EstadoReserva.valueOf(body.get("estado"));
            return reservaService.cambiarEstado(id, nuevoEstado);
        } catch (IllegalArgumentException | NullPointerException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Estado de reserva inválido. Envía un JSON como {\"estado\": \"CONFIRMADA\"} usando un valor existente del enum EstadoReserva.");
        }
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Reserva registrarReserva(@RequestBody Reserva reserva, Authentication authentication) {
        if (SecurityUtils.isCliente(authentication)) {
            reserva.setNombreCliente(SecurityUtils.username(authentication));
            reserva.setEstado(null);
        }
        return reservaService.registrarReserva(reserva);
    }

    @PutMapping("/{id}")
    public Reserva actualizarReserva(@PathVariable Long id, @RequestBody Reserva reserva) { return reservaService.actualizarReserva(id, reserva); }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminarReserva(@PathVariable Long id) { reservaService.eliminarReserva(id); }

    private void validarAccesoClienteAReserva(Reserva reserva, Authentication authentication) {
        if (SecurityUtils.isCliente(authentication)) {
            String username = SecurityUtils.username(authentication);
            if (reserva.getNombreCliente() == null || !reserva.getNombreCliente().equalsIgnoreCase(username)) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                        "No puedes ver reservas de otro cliente. Inicia sesión con el cliente dueño de la reserva.");
            }
        }
    }
}
