package com.elsoldorado.app.controller;

import com.elsoldorado.app.dto.request.LoginRequestDTO;
import com.elsoldorado.app.dto.response.LoginResponseDTO;
import com.elsoldorado.app.security.JwtService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;

    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody LoginRequestDTO request) {
        try {
            if (request.getUsername() == null || request.getUsername().isBlank()
                    || request.getPassword() == null || request.getPassword().isBlank()) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                        .body(error(HttpStatus.BAD_REQUEST, "Username y password son obligatorios.",
                                "Envía un JSON como {\"username\": \"admin\", \"password\": \"admin123\"}."));
            }

            Authentication authentication = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(
                            request.getUsername(),
                            request.getPassword()
                    )
            );

            UserDetails userDetails = (UserDetails) authentication.getPrincipal();
            String token = jwtService.generarToken(userDetails);

            return ResponseEntity.ok(new LoginResponseDTO(token, userDetails.getUsername()));

        } catch (BadCredentialsException e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(error(HttpStatus.UNAUTHORIZED, "Credenciales incorrectas.",
                            "Verifica usuario y contraseña. Usuarios de prueba: admin/admin123, empleado/empleado123, cliente/cliente123."));
        }
    }

    @GetMapping("/public")
    public String publico() {
        return "Endpoint público - sin autenticación";
    }

    @GetMapping("/user/home")
    public String user() {
        return "Bienvenido CLIENTE/EMPLEADO/ADMIN";
    }

    @GetMapping("/admin/home")
    public String admin() {
        return "Bienvenido ADMIN";
    }

    @GetMapping("/empleados/home")
    public String empleados() {
        return "Zona empleados y administradores";
    }

    private Map<String, Object> error(HttpStatus status, String message, String solution) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("timestamp", LocalDateTime.now());
        body.put("status", status.value());
        body.put("error", status.getReasonPhrase());
        body.put("message", message);
        body.put("solution", solution);
        return body;
    }
}
