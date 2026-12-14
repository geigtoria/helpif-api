package br.edu.ifrn.helpif_api.mappers;

import br.edu.ifrn.helpif_api.dtos.*;
import br.edu.ifrn.helpif_api.entities.*;
import org.mapstruct.*;
import java.util.List;

@Mapper(componentModel = "spring")
public interface UsuarioMapper {
    @Mapping(target = "setorId", source = "setor.id")
    UsuarioResponseDTO toResponse(Usuario entity);

    List<UsuarioResponseDTO> toResponseList(List<Usuario> entities);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "senha", ignore = true)
    @Mapping(target = "tipo", ignore = true)
    @Mapping(target = "setor", ignore = true)
    @Mapping(target = "ativo", ignore = true)
    @Mapping(target = "chamadosAbertos", ignore = true)
    @Mapping(target = "chamadosAtribuidos", ignore = true)
    Usuario toEntity(UsuarioRequestDTO dto);

    @InheritConfiguration(name = "toEntity")
    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    void atualizar(UsuarioRequestDTO dto, @MappingTarget Usuario entity);
}
