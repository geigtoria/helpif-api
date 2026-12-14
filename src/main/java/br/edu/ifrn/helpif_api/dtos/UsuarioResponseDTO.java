package br.edu.ifrn.helpif_api.dtos;

import br.edu.ifrn.helpif_api.entities.TipoUsuario;

public record UsuarioResponseDTO(
        Long id, String nome, String email, String matricula,
        TipoUsuario tipo, Long setorId, boolean ativo
) {}
