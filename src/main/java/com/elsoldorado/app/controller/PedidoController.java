package com.elsoldorado.app.controller;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import com.elsoldorado.app.model.EstadoPedido;
import com.elsoldorado.app.model.Pedido;
import com.elsoldorado.app.security.SecurityUtils;
import com.elsoldorado.app.service.PedidoService;

@RestController
@RequestMapping("/pedidos")
public class PedidoController {
     private final PedidoService pedidoService;

    public PedidoController(PedidoService pedidoService) { this.pedidoService = pedidoService; }

    @GetMapping
    public List<Pedido> listarPedidos(Authentication authentication) {
        if (SecurityUtils.isCliente(authentication)) {
            return pedidoService.buscarPorCliente(SecurityUtils.username(authentication));
        }
        return pedidoService.listarPedidos();
    }

    @GetMapping("/{id}")
    public Pedido obtenerPedidoPorId(@PathVariable Long id, Authentication authentication) {
        Pedido pedido = pedidoService.buscarPorId(id);
        if (pedido == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Pedido no encontrado. Verifica el id enviado.");
        validarAccesoClienteAPedido(pedido, authentication);
        return pedido;
    }

    @GetMapping("/buscar")
    public List<Pedido> buscarPorCliente(@RequestParam String cliente, Authentication authentication) {
        if (SecurityUtils.isCliente(authentication)) {
            String username = SecurityUtils.username(authentication);
            if (!username.equalsIgnoreCase(cliente)) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                        "Solo puedes consultar tus propios pedidos. Usa el cliente autenticado: " + username);
            }
        }
        return pedidoService.buscarPorCliente(cliente);
    }

    @GetMapping("/estado/{estado}/desde")
    public List<Pedido> buscarPorEstadoDesde(@PathVariable EstadoPedido estado, @RequestParam LocalDateTime fechaHora,
                                             Authentication authentication) {
        if (SecurityUtils.isCliente(authentication)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "Los clientes no pueden consultar pedidos globales por estado. Usa GET /pedidos para ver tus propios pedidos.");
        }
        return pedidoService.buscarPorEstadoDesde(estado, fechaHora);
    }

    @PatchMapping("/{id}/estado")
    public Pedido cambiarEstado(@PathVariable Long id, @RequestBody Map<String, String> body) {
        try {
            EstadoPedido nuevoEstado = EstadoPedido.valueOf(body.get("estado"));
            return pedidoService.cambiarEstado(id, nuevoEstado);
        } catch (IllegalArgumentException | NullPointerException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Estado de pedido inválido. Envía un JSON como {\"estado\": \"PREPARANDO\"} usando un valor existente del enum EstadoPedido.");
        }
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Pedido registrarPedido(@RequestBody Pedido pedido, Authentication authentication) {
        if (SecurityUtils.isCliente(authentication)) {
            pedido.setNombreCliente(SecurityUtils.username(authentication));
            pedido.setEstado(null);
        }
        return pedidoService.registrarPedido(pedido);
    }

    @PutMapping("/{id}")
    public Pedido actualizarPedido(@PathVariable Long id, @RequestBody Pedido pedido) { return pedidoService.actualizarPedido(id, pedido); }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminarPedido(@PathVariable Long id) { pedidoService.eliminarPedido(id); }

    private void validarAccesoClienteAPedido(Pedido pedido, Authentication authentication) {
        if (SecurityUtils.isCliente(authentication)) {
            String username = SecurityUtils.username(authentication);
            if (pedido.getNombreCliente() == null || !pedido.getNombreCliente().equalsIgnoreCase(username)) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                        "No puedes ver pedidos de otro cliente. Inicia sesión con el cliente dueño del pedido.");
            }
        }
    }
}
