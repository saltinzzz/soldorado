package com.elsoldorado.app.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.elsoldorado.app.security.JwtAuthFilter;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Configuration
@EnableWebSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    private final JwtAuthFilter jwtAuthFilter;
    private final ObjectMapper objectMapper;

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
            .csrf(csrf -> csrf.disable())
            .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .exceptionHandling(exception -> exception
                .authenticationEntryPoint(authenticationEntryPoint())
                .accessDeniedHandler(accessDeniedHandler())
            )
            .authorizeHttpRequests(auth -> auth
                // Endpoints públicos
                .requestMatchers(HttpMethod.POST, "/auth/login").permitAll()
                .requestMatchers(HttpMethod.GET, "/auth/public", "/actuator/health").permitAll()
                .requestMatchers(HttpMethod.GET, "/", "/historia").permitAll()
                .requestMatchers(HttpMethod.GET, "/menu", "/menu/**").permitAll()
                .requestMatchers(HttpMethod.GET, "/categorias", "/categorias/**").permitAll()
                .requestMatchers(HttpMethod.GET, "/mesas/disponibles", "/mesas/disponibles/**").permitAll()

                // Endpoints de prueba por rol
                .requestMatchers(HttpMethod.GET, "/auth/admin/**").hasRole("ADMIN")
                .requestMatchers(HttpMethod.GET, "/auth/empleados/**").hasAnyRole("EMPLEADO", "ADMIN")
                .requestMatchers(HttpMethod.GET, "/auth/user/**").hasAnyRole("CLIENTE", "EMPLEADO", "ADMIN")

                // Reservas
                // CLIENTE: crea y ve solo sus reservas desde la lógica del controller/service.
                // EMPLEADO: solo visualiza todas.
                // ADMIN: crea y visualiza todas.
                .requestMatchers(HttpMethod.POST, "/reservas").hasAnyRole("CLIENTE", "ADMIN")
                .requestMatchers(HttpMethod.GET, "/reservas", "/reservas/**").hasAnyRole("CLIENTE", "EMPLEADO", "ADMIN")
                .requestMatchers(HttpMethod.PATCH, "/reservas/**").hasAnyRole("EMPLEADO", "ADMIN")
                .requestMatchers(HttpMethod.PUT, "/reservas/**").hasRole("ADMIN")
                .requestMatchers(HttpMethod.DELETE, "/reservas/**").hasRole("ADMIN")

                // Pedidos
                // CLIENTE: crea y ve solo sus pedidos desde la lógica del controller/service.
                // EMPLEADO y ADMIN: visualizan todos y actualizan estados.
                .requestMatchers(HttpMethod.POST, "/pedidos").hasAnyRole("CLIENTE", "EMPLEADO", "ADMIN")
                .requestMatchers(HttpMethod.GET, "/pedidos", "/pedidos/**").hasAnyRole("CLIENTE", "EMPLEADO", "ADMIN")
                .requestMatchers(HttpMethod.PATCH, "/pedidos/**").hasAnyRole("EMPLEADO", "ADMIN")
                .requestMatchers(HttpMethod.PUT, "/pedidos/**").hasAnyRole("EMPLEADO", "ADMIN")
                .requestMatchers(HttpMethod.DELETE, "/pedidos/**").hasAnyRole("EMPLEADO", "ADMIN")

                // Mesas
                // Público: solo mesas disponibles. Empleado/Admin: gestión interna. Admin: creación/eliminación.
                .requestMatchers(HttpMethod.GET, "/mesas", "/mesas/**").hasAnyRole("EMPLEADO", "ADMIN")
                .requestMatchers(HttpMethod.POST, "/mesas").hasRole("ADMIN")
                .requestMatchers(HttpMethod.PATCH, "/mesas/**").hasAnyRole("EMPLEADO", "ADMIN")
                .requestMatchers(HttpMethod.PUT, "/mesas/**").hasAnyRole("EMPLEADO", "ADMIN")
                .requestMatchers(HttpMethod.DELETE, "/mesas/**").hasRole("ADMIN")

                // Administración
                .requestMatchers("/usuarios", "/usuarios/**").hasRole("ADMIN")
                .requestMatchers(HttpMethod.POST, "/menu", "/menu/**", "/categorias", "/categorias/**").hasRole("ADMIN")
                .requestMatchers(HttpMethod.PUT, "/menu", "/menu/**", "/categorias", "/categorias/**").hasRole("ADMIN")
                .requestMatchers(HttpMethod.DELETE, "/menu", "/menu/**", "/categorias", "/categorias/**").hasRole("ADMIN")

                .anyRequest().authenticated()
            )
            .authenticationProvider(authenticationProvider(userDetailsService(), passwordEncoder()))
            .addFilterBefore(jwtAuthFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    @Bean
    public UserDetailsService userDetailsService() {
        UserDetails admin = User.withUsername("admin")
                .password(passwordEncoder().encode("admin123"))
                .roles("ADMIN")
                .build();

        UserDetails empleado = User.withUsername("empleado")
                .password(passwordEncoder().encode("empleado123"))
                .roles("EMPLEADO")
                .build();

        UserDetails cliente = User.withUsername("cliente")
                .password(passwordEncoder().encode("cliente123"))
                .roles("CLIENTE")
                .build();

        return new InMemoryUserDetailsManager(admin, empleado, cliente);
    }

    @SuppressWarnings("deprecation")
    @Bean
    public AuthenticationProvider authenticationProvider(UserDetailsService userDetailsService, PasswordEncoder passwordEncoder) {
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider();
        provider.setUserDetailsService(userDetailsService);
        provider.setPasswordEncoder(passwordEncoder);
        return provider;
    }

    @Bean
    public AuthenticationManager authenticationManager(UserDetailsService userDetailsService, PasswordEncoder passwordEncoder) {
        return new ProviderManager(List.of(authenticationProvider(userDetailsService, passwordEncoder)));
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public AuthenticationEntryPoint authenticationEntryPoint() {
        return (request, response, authException) -> writeError(response, HttpServletResponse.SC_UNAUTHORIZED,
                "Unauthorized", "No estás autenticado. Inicia sesión en /auth/login y envía el token en el header: Authorization: Bearer <token>.");
    }

    @Bean
    public AccessDeniedHandler accessDeniedHandler() {
        return (request, response, accessDeniedException) -> writeError(response, HttpServletResponse.SC_FORBIDDEN,
                "Forbidden", "No tienes permisos para esta acción. Revisa el rol del usuario autenticado o usa una cuenta autorizada.");
    }

    private void writeError(HttpServletResponse response, int status, String error, String message) throws IOException {
        response.setStatus(status);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("timestamp", LocalDateTime.now().toString());
        body.put("status", status);
        body.put("error", error);
        body.put("message", message);
        body.put("solution", status == HttpServletResponse.SC_UNAUTHORIZED
                ? "Haz login, copia el token y vuelve a intentar con Authorization: Bearer <token>."
                : "Usa un usuario con el rol requerido para este endpoint o ajusta las reglas de SecurityConfig si la regla de negocio cambió.");
        objectMapper.writeValue(response.getOutputStream(), body);
    }
}
