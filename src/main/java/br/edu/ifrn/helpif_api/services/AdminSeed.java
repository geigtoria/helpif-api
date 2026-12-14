package br.edu.ifrn.helpif_api.services;

import br.edu.ifrn.helpif_api.dtos.UsuarioRequestDTO;
import br.edu.ifrn.helpif_api.entities.TipoUsuario;
import br.edu.ifrn.helpif_api.repositories.UsuarioRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

@Component
public class AdminSeed implements CommandLineRunner {
    private final UsuarioRepository repository;
    private final UsuarioService service;
    private final String senha;

    public AdminSeed(UsuarioRepository repository, UsuarioService service, @Value("${ADMIN_PASSWORD}") String senha) {
        this.repository = repository;
        this.service = service;
        this.senha = senha;
    }

    public void run(String... args) {
        String email = "admin@helpif.local";
        if (!repository.existsByEmailIgnoreCase(email))
            service.criar(new UsuarioRequestDTO("Administrador", email, "ADMIN", senha, null), TipoUsuario.ADMIN);
    }
}
