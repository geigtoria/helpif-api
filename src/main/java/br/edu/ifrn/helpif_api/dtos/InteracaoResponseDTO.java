package br.edu.ifrn.helpif_api.dtos;

import java.time.LocalDateTime;

public record InteracaoResponseDTO(Long id, String texto, LocalDateTime dataHora, Long autorId) {}
