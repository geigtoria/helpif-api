package br.edu.ifrn.helpif_api.mappers;

import br.edu.ifrn.helpif_api.dtos.*;
import br.edu.ifrn.helpif_api.entities.*;
import org.mapstruct.*;
import java.util.List;

@Mapper(componentModel = "spring")
public interface ChamadoMapper {
    @Mapping(target = "categoriaId", source = "categoria.id")
    @Mapping(target = "categoriaNome", source = "categoria.nome")
    @Mapping(target = "solicitanteId", source = "solicitante.id")
    @Mapping(target = "tecnicoId", source = "tecnico.id")
    ChamadoResponseDTO toResponse(Chamado entity);

    List<ChamadoResponseDTO> toResponseList(List<Chamado> entities);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "status", ignore = true)
    @Mapping(target = "dataAbertura", ignore = true)
    @Mapping(target = "tecnico", ignore = true)
    @Mapping(target = "solicitante", ignore = true)
    @Mapping(target = "categoria", ignore = true)
    @Mapping(target = "solucao", ignore = true)
    @Mapping(target = "dataFechamento", ignore = true)
    @Mapping(target = "interacoes", ignore = true)
    Chamado toEntity(ChamadoRequestDTO dto);
}
