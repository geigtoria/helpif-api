package br.edu.ifrn.helpif_api.security;

import br.edu.ifrn.helpif_api.entities.Usuario;
import jakarta.servlet.*;
import jakarta.servlet.http.*;
import java.io.IOException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.*;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.web.filter.OncePerRequestFilter;

@lombok.RequiredArgsConstructor
class JwtFilter extends OncePerRequestFilter {
    private final TokenService tokens;
    private final UserDetailsService usuarios;

    @Override
    protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain)
            throws IOException, ServletException {
        String header = req.getHeader("Authorization");
        if (header != null && header.startsWith("Bearer ")) {
            try {
                var jwt = tokens.validar(header.substring(7));
                Usuario usuario = (Usuario) usuarios.loadUserByUsername(jwt.getSubject());
                if (usuario.isEnabled() && usuario.getId().toString().equals(jwt.getClaimAsString("uid"))
                        && usuario.getTipo().name().equals(jwt.getClaimAsString("perfil"))) {
                    SecurityContextHolder.getContext().setAuthentication(
                            new UsernamePasswordAuthenticationToken(usuario, null, usuario.getAuthorities()));
                }
            } catch (JwtException | UsernameNotFoundException | IllegalArgumentException ex) {
                SecurityContextHolder.clearContext();
            }
        }
        chain.doFilter(req, res);
    }
}
