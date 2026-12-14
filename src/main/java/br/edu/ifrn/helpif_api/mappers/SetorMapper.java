package br.edu.ifrn.helpif_api.mappers;

import br.edu.ifrn.helpif_api.dtos.*;
import br.edu.ifrn.helpif_api.entities.*;
import org.mapstruct.*;
import java.util.List;

@Mapper(componentModel = "spring")
public interface SetorMapper {

    SetorResponseDTO toResponse(Setor entity);

    List<SetorResponseDTO> toResponseList(List<Setor> entities);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "categorias", ignore = true)
    @Mapping(target = "tecnicos", ignore = true)
    Setor toEntity(SetorRequestDTO dto);

    @InheritConfiguration(name = "toEntity")
    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    void atualizar(SetorRequestDTO dto, @MappingTarget Setor entity);
}
