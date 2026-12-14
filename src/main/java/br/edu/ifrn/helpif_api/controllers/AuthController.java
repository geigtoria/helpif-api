package br.edu.ifrn.helpif_api.controllers;

import br.edu.ifrn.helpif_api.dtos.*;
import br.edu.ifrn.helpif_api.services.UsuarioService;
import br.edu.ifrn.helpif_api.entities.TipoUsuario;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.HttpStatus;

@RestController
@RequestMapping("/auth")
@lombok.RequiredArgsConstructor
public class AuthController {
    private final UsuarioService service;

    @PostMapping("/registrar")
    @ResponseStatus(HttpStatus.CREATED)
    public UsuarioResponseDTO registrar(@Valid @RequestBody UsuarioRequestDTO dto) {
        return service.criar(dto, TipoUsuario.SOLICITANTE);
    }

    @PostMapping("/login")
    public TokenDTO login(@Valid @RequestBody LoginDTO dto) {
        return service.login(dto);
    }
}
