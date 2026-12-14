package br.edu.ifrn.helpif_api.security;

import br.edu.ifrn.helpif_api.entities.Usuario;
import br.edu.ifrn.helpif_api.repositories.UsuarioRepository;
import br.edu.ifrn.helpif_api.exceptions.GlobalExceptionHandler.ErroResponse;
import jakarta.servlet.http.*;
import org.springframework.context.annotation.*;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.*;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import static org.springframework.http.HttpMethod.*;
import java.io.IOException;
import java.time.LocalDateTime;

@Configuration
@EnableMethodSecurity
public class SecurityConfig {
    @Bean
    BCryptPasswordEncoder encoder() { return new BCryptPasswordEncoder(); }

    @Bean
    UserDetailsService usuarios(UsuarioRepository repository) {
        return email -> repository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new UsernameNotFoundException("Conta não encontrada"));
    }

    @Bean
    SecurityFilterChain security(HttpSecurity http, TokenService tokens, UserDetailsService usuarios) throws Exception {
        return http.csrf(c -> c.disable())
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .requestCache(c -> c.disable())
                .exceptionHandling(e -> e
                        .authenticationEntryPoint((req, res, ex) -> erro(req, res, 401, "Autenticação necessária"))
                        .accessDeniedHandler((req, res, ex) -> erro(req, res, 403, "Acesso negado")))
                .authorizeHttpRequests(r -> r
                        .requestMatchers(POST, "/auth/login", "/auth/registrar").permitAll()
                        .requestMatchers(POST, "/chamados").hasRole("SOLICITANTE")
                        .requestMatchers(POST, "/chamados/*/interacoes").hasAnyRole("SOLICITANTE", "TECNICO")
                        .requestMatchers(PATCH, "/chamados/*/cancelar").hasRole("SOLICITANTE")
                        .requestMatchers(PATCH, "/chamados/*/assumir", "/chamados/*/resolver").hasRole("TECNICO")
                        .requestMatchers(GET, "/chamados", "/chamados/*").authenticated()
                        .requestMatchers("/usuarios/**", "/categorias/**", "/setores/**").hasRole("ADMIN")
                        .anyRequest().denyAll())
                .addFilterBefore(new JwtFilter(tokens, usuarios), UsernamePasswordAuthenticationFilter.class)
                .build();
    }

    private void erro(HttpServletRequest req, HttpServletResponse res, int status, String mensagem) throws IOException {
        res.setStatus(status);
        res.setContentType("application/json;charset=UTF-8");
        res.getWriter().write(JSON.writeValueAsString(
                new ErroResponse(LocalDateTime.now(), status, mensagem, req.getRequestURI())));
    }

    private static final tools.jackson.databind.json.JsonMapper JSON = new tools.jackson.databind.json.JsonMapper();
}
