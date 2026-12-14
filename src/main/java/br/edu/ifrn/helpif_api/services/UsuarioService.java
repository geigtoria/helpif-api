package br.edu.ifrn.helpif_api.services;

import br.edu.ifrn.helpif_api.dtos.*;
import br.edu.ifrn.helpif_api.mappers.*;
import br.edu.ifrn.helpif_api.dtos.UsuarioRequestDTO;
import br.edu.ifrn.helpif_api.dtos.UsuarioResponseDTO;
import br.edu.ifrn.helpif_api.entities.*;
import br.edu.ifrn.helpif_api.exceptions.RegraNegocioException;
import br.edu.ifrn.helpif_api.repositories.SetorRepository;
import br.edu.ifrn.helpif_api.repositories.UsuarioRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@lombok.RequiredArgsConstructor
public class UsuarioService {
    private final br.edu.ifrn.helpif_api.security.TokenService tokens;

    @Transactional(readOnly = true)
    public TokenDTO login(LoginDTO dto) {
        Usuario usuario = repository.findByEmailIgnoreCase(dto.email())
                .filter(Usuario::isAtivo)
                .filter(u -> encoder.matches(dto.senha(), u.getSenha()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Credenciais inválidas"));
        return new TokenDTO(tokens.emitir(usuario));
    }

    private final UsuarioRepository repository;
    private final SetorRepository setorRepository;

    private final UsuarioMapper mapper;

    private final org.springframework.security.crypto.password.PasswordEncoder encoder;
    private final br.edu.ifrn.helpif_api.repositories.ChamadoRepository chamados;

    @Transactional
    public UsuarioResponseDTO criar(UsuarioRequestDTO dto, TipoUsuario tipo) {
        if (repository.existsByEmailIgnoreCase(dto.email().trim())) {
            throw new RegraNegocioException("Email já cadastrado");
        }
        Usuario usuario = mapper.toEntity(dto);
        usuario.setTipo(tipo);
        preencher(usuario, dto);
        return mapper.toResponse(repository.saveAndFlush(usuario));
    }

    @Transactional(readOnly = true)
    public Page<UsuarioResponseDTO> listar(String nome, TipoUsuario tipo,
                                           Long setorId, Pageable pageable) {
        String filtroNome = nome == null || nome.isBlank() ? null : nome.trim();
        return repository.filtrar(filtroNome, tipo, setorId, pageable)
                .map(mapper::toResponse);
    }

    @Transactional(readOnly = true)
    public UsuarioResponseDTO buscarPorId(Long id) {
        return mapper.toResponse(encontrarUsuario(id));
    }

    @Transactional
    public UsuarioResponseDTO atualizar(Long id, UsuarioRequestDTO dto) {
        Usuario usuario = encontrarUsuario(id);
        if (repository.existsByEmailIgnoreCaseAndIdNot(dto.email().trim(), id)) {
            throw new RegraNegocioException("Email já cadastrado");
        }
        exigirTecnico(usuario);
        if (!usuario.getSetor().getId().equals(dto.setorId())) verificarPendencias(id);
        mapper.atualizar(dto, usuario);
        preencher(usuario, dto);
        return mapper.toResponse(repository.saveAndFlush(usuario));
    }

    @Transactional
    public void desativar(Long id) {
        Usuario usuario = encontrarUsuario(id);
        exigirTecnico(usuario);
        verificarPendencias(id);
        usuario.setAtivo(false);
    }

    private void verificarPendencias(Long id) {
        if (chamados.existsByTecnico_IdAndStatus(id, StatusChamado.EM_ATENDIMENTO))
            throw new RegraNegocioException("Técnico com atendimento em andamento");
    }

    private void exigirTecnico(Usuario usuario) {
        if (usuario.getTipo() != TipoUsuario.TECNICO)
            throw new RegraNegocioException("Operação exclusiva para cadastro técnico");
    }

    private void preencher(Usuario usuario, UsuarioRequestDTO dto) {
        Setor setor = null;
        if (usuario.getTipo() == TipoUsuario.TECNICO && dto.setorId() == null) {
            throw new RegraNegocioException("Técnico deve pertencer a um setor");
        }
        if (usuario.getTipo() == TipoUsuario.TECNICO) {
            setor = setorRepository.findById(dto.setorId())
                    .orElseThrow(() -> new ResponseStatusException(
                            HttpStatus.NOT_FOUND, "Setor não encontrado"));
        }
        usuario.setNome(dto.nome().trim());
        usuario.setEmail(dto.email().trim());
        usuario.setMatricula(dto.matricula().trim());
        if (dto.senha().getBytes(java.nio.charset.StandardCharsets.UTF_8).length > 72)
            throw new RegraNegocioException("Senha excede 72 bytes");
        usuario.setAtivo(true);
        usuario.setSenha(encoder.encode(dto.senha()));
        usuario.setSetor(setor);
    }

    private Usuario encontrarUsuario(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Usuário não encontrado"));
    }
}
