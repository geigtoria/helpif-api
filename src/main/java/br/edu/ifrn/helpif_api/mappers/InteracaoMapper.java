package br.edu.ifrn.helpif_api.mappers;

import br.edu.ifrn.helpif_api.dtos.*;
import br.edu.ifrn.helpif_api.entities.*;
import org.mapstruct.*;
import java.util.List;

@Mapper(componentModel = "spring")
public interface InteracaoMapper {
    @Mapping(target = "autorId", source = "autor.id")
    InteracaoResponseDTO toResponse(Interacao entity);

    List<InteracaoResponseDTO> toResponseList(List<Interacao> entities);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "autor", ignore = true)
    @Mapping(target = "chamado", ignore = true)
    @Mapping(target = "dataHora", ignore = true)
    Interacao toEntity(InteracaoRequestDTO dto);
}
