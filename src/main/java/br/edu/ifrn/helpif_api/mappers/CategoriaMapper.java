package br.edu.ifrn.helpif_api.mappers;

import br.edu.ifrn.helpif_api.dtos.*;
import br.edu.ifrn.helpif_api.entities.*;
import org.mapstruct.*;
import java.util.List;

@Mapper(componentModel = "spring")
public interface CategoriaMapper {
    @Mapping(target = "setorId", source = "setor.id")
    CategoriaResponseDTO toResponse(Categoria entity);

    List<CategoriaResponseDTO> toResponseList(List<Categoria> entities);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "setor", ignore = true)
    @Mapping(target = "chamados", ignore = true)
    Categoria toEntity(CategoriaRequestDTO dto);

    @InheritConfiguration(name = "toEntity")
    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    void atualizar(CategoriaRequestDTO dto, @MappingTarget Categoria entity);
}
