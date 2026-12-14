package br.edu.ifrn.helpif_api.dtos;


public record CategoriaResponseDTO(
        Long id,
        String nome,
        String descricao,
        Long setorId
) {}
