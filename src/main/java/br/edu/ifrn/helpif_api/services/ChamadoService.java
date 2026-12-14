package br.edu.ifrn.helpif_api.services;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import br.edu.ifrn.helpif_api.mappers.*;
import br.edu.ifrn.helpif_api.dtos.*;
import br.edu.ifrn.helpif_api.entities.*;
import br.edu.ifrn.helpif_api.exceptions.RegraNegocioException;
import br.edu.ifrn.helpif_api.repositories.*;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.time.LocalDateTime;

@Service
@lombok.RequiredArgsConstructor
public class ChamadoService {
    private final ChamadoRepository repository;
    private final UsuarioRepository usuarioRepository;
    private final CategoriaRepository categoriaRepository;
    private final InteracaoRepository interacaoRepository;

    private final InteracaoMapper interacaoMapper;
    private final ChamadoMapper mapper;

    @Transactional
    @PreAuthorize("hasRole('SOLICITANTE')")
    public ChamadoResponseDTO abrir(Long usuarioId, ChamadoRequestDTO dto) {
        Usuario solicitante = encontrarUsuario(usuarioId);
        if (solicitante.getTipo() != TipoUsuario.SOLICITANTE) {
            throw new RegraNegocioException("Apenas solicitantes podem abrir chamados");
        }
        Categoria categoria = categoriaRepository.findById(dto.categoriaId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Categoria não encontrada"));
        Chamado chamado = mapper.toEntity(dto);
        chamado.setTitulo(dto.titulo().trim());
        chamado.setDescricao(dto.descricao().trim());
        chamado.setLocal(dto.local().trim());
        chamado.setPatrimonio(dto.patrimonio());
        chamado.setPrioridade(dto.prioridade() == null ? Prioridade.MEDIA : dto.prioridade());
        chamado.setStatus(StatusChamado.ABERTO);
        chamado.setDataAbertura(LocalDateTime.now());
        chamado.setSolicitante(solicitante);
        chamado.setCategoria(categoria);
        return mapper.toResponse(repository.save(chamado));
    }

    @Transactional(readOnly = true)
    public Page<ChamadoResponseDTO> listar(Long atorId, StatusChamado status, Prioridade prioridade,
            Long setorId, Long categoriaId, Long solicitanteId, Long tecnicoId,
            LocalDateTime dataInicio, LocalDateTime dataFim, Pageable pageable) {
        if (dataInicio != null && dataFim != null && dataInicio.isAfter(dataFim)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Data inicial deve ser anterior ou igual à data final");
        }
        Usuario ator = encontrarUsuario(atorId);
        if (ator.getTipo() == TipoUsuario.SOLICITANTE) solicitanteId = atorId;
        if (ator.getTipo() == TipoUsuario.TECNICO) setorId = ator.getSetor().getId();
        return repository.filtrar(status, prioridade, setorId, categoriaId, solicitanteId,
                tecnicoId, dataInicio, dataFim, pageable).map(mapper::toResponse);
    }

    @Transactional(readOnly = true)
    public Page<ChamadoResponseDTO> listarPorUsuario(Long atorId, Long usuarioId, StatusChamado status, Pageable pageable) {
        Usuario usuario = encontrarUsuario(usuarioId);
        Long solicitanteId = usuario.getTipo() == TipoUsuario.SOLICITANTE ? usuarioId : null;
        Long tecnicoId = usuario.getTipo() == TipoUsuario.TECNICO ? usuarioId : null;
        return listar(atorId, status, null, null, null, solicitanteId, tecnicoId, null, null, pageable);
    }

    @Transactional(readOnly = true)
    public ChamadoDetalheDTO buscarPorId(Long id, Long usuarioId) {
        Chamado chamado = repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Chamado não encontrado"));
        verificarAcesso(chamado, encontrarUsuario(usuarioId));
        var interacoes = interacaoMapper.toResponseList(interacaoRepository.findByChamado_IdOrderByDataHoraAscIdAsc(id));
        return new ChamadoDetalheDTO(mapper.toResponse(chamado), interacoes);
    }

    @Transactional
    public ChamadoResponseDTO assumir(Long id, Long usuarioId) {
        Chamado chamado = encontrarParaAtualizar(id);
        Usuario tecnico = encontrarUsuario(usuarioId);
        if (tecnico.getTipo() != TipoUsuario.TECNICO) throw new AccessDeniedException("Perfil inválido");
        verificarAcesso(chamado, tecnico);
        exigirStatus(chamado, StatusChamado.ABERTO);
        chamado.setTecnico(tecnico);
        chamado.setStatus(StatusChamado.EM_ATENDIMENTO);
        return mapper.toResponse(repository.save(chamado));
    }

    @Transactional
    public ChamadoResponseDTO resolver(Long id, Long usuarioId, ResolverChamadoDTO dto) {
        Chamado chamado = encontrarParaAtualizar(id);
        verificarAcesso(chamado, encontrarUsuario(usuarioId));
        exigirStatus(chamado, StatusChamado.EM_ATENDIMENTO);
        if (chamado.getTecnico() == null || !chamado.getTecnico().getId().equals(usuarioId)) {
            throw new AccessDeniedException("Somente o técnico atribuído pode resolver o chamado");
        }
        if (dto.solucao() == null || dto.solucao().isBlank()) {
            throw new RegraNegocioException("A solução é obrigatória");
        }
        chamado.setSolucao(dto.solucao().trim());
        chamado.setStatus(StatusChamado.RESOLVIDO);
        chamado.setDataFechamento(LocalDateTime.now());
        return mapper.toResponse(repository.save(chamado));
    }

    @Transactional
    public ChamadoResponseDTO cancelar(Long id, Long usuarioId) {
        Chamado chamado = encontrarParaAtualizar(id);
        exigirStatus(chamado, StatusChamado.ABERTO);
        if (!chamado.getSolicitante().getId().equals(usuarioId)) {
            throw new AccessDeniedException("Somente o próprio solicitante pode cancelar o chamado");
        }
        chamado.setStatus(StatusChamado.CANCELADO);
        chamado.setDataFechamento(LocalDateTime.now());
        return mapper.toResponse(repository.save(chamado));
    }

    @Transactional
    public InteracaoResponseDTO registrarInteracao(Long id, Long usuarioId, InteracaoRequestDTO dto) {
        Chamado chamado = encontrarParaAtualizar(id);
        Usuario autor = encontrarUsuario(usuarioId);
        verificarAcesso(chamado, autor);
        if (chamado.getStatus() == StatusChamado.RESOLVIDO || chamado.getStatus() == StatusChamado.CANCELADO) {
            throw new RegraNegocioException("Chamado encerrado não aceita novas interações");
        }
        boolean solicitante = chamado.getSolicitante().getId().equals(autor.getId());
        boolean tecnico = chamado.getTecnico() != null && chamado.getTecnico().getId().equals(autor.getId());
        if (!solicitante && !tecnico) {
            throw new AccessDeniedException("Apenas o solicitante e o técnico atribuído podem registrar interações");
        }
        Interacao interacao = interacaoMapper.toEntity(dto);
        interacao.setTexto(dto.texto().trim());
        interacao.setDataHora(LocalDateTime.now());
        interacao.setChamado(chamado);
        interacao.setAutor(autor);
        return interacaoMapper.toResponse(interacaoRepository.save(interacao));
    }

    private void verificarAcesso(Chamado chamado, Usuario ator) {
        boolean permitido = switch (ator.getTipo()) {
            case ADMIN -> true;
            case SOLICITANTE -> ator.getId().equals(chamado.getSolicitante().getId());
            case TECNICO -> ator.getSetor() != null
                    && ator.getSetor().getId().equals(chamado.getCategoria().getSetor().getId());
        };
        if (!permitido) throw new AccessDeniedException("Chamado fora do seu acesso");
    }

    private Chamado encontrarParaAtualizar(Long id) {
        return repository.buscarParaAtualizar(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Chamado não encontrado"));
    }

    private Usuario encontrarUsuario(Long id) {
        return usuarioRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Usuário não encontrado"));
    }

    private void exigirStatus(Chamado chamado, StatusChamado status) {
        if (chamado.getStatus() != status) {
            throw new RegraNegocioException("Ação não permitida para o status atual do chamado");
        }
    }
}
