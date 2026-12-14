package br.edu.ifrn.helpif_api.dtos;

import br.edu.ifrn.helpif_api.entities.*;
import java.time.LocalDateTime;

public record ChamadoResponseDTO(
        Long id, String titulo, String descricao, String local, String patrimonio,
        Prioridade prioridade, StatusChamado status,
        LocalDateTime dataAbertura, LocalDateTime dataFechamento, String solucao,
        Long solicitanteId, Long categoriaId, Long tecnicoId, String categoriaNome
) {}
