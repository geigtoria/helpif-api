package br.edu.ifrn.helpif_api;

import br.edu.ifrn.helpif_api.entities.TipoUsuario;
import br.edu.ifrn.helpif_api.repositories.UsuarioRepository;
import br.edu.ifrn.helpif_api.security.TokenService;
import br.edu.ifrn.helpif_api.dtos.UsuarioRequestDTO;
import br.edu.ifrn.helpif_api.services.UsuarioService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.security.web.FilterChainProxy;
import tools.jackson.databind.json.JsonMapper;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@Transactional
class AutorizacaoTest {
    private final MockMvc mvc;
    private final UsuarioService service;
    private final UsuarioRepository usuarios;
    private final TokenService tokens;

    @Autowired
    AutorizacaoTest(WebApplicationContext context, FilterChainProxy security, UsuarioService service,
                    UsuarioRepository usuarios, TokenService tokens) {
        this.mvc = MockMvcBuilders.webAppContextSetup(context).addFilters(security).build();
        this.service = service;
        this.usuarios = usuarios;
        this.tokens = tokens;
    }

    private String conta(TipoUsuario tipo, Long setor) {
        String email = UUID.randomUUID() + "@example.org";
        var dto = new UsuarioRequestDTO("Teste", email, "100", "Teste1234", setor);
        var conta = service.criar(dto, tipo);
        return "Bearer " + tokens.emitir(usuarios.findById(conta.id()).orElseThrow());
    }

    @Test
    void exigeAutenticacao() throws Exception {
        mvc.perform(get("/chamados")).andExpect(status().isUnauthorized()).andExpect(jsonPath("$.status").value(401));
        mvc.perform(get("/chamados").header("Authorization", "Bearer invalido"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void protegeChamadoPorDonoESetor() throws Exception {
        String dono = conta(TipoUsuario.SOLICITANTE, null);
        String outro = conta(TipoUsuario.SOLICITANTE, null);
        String tecnico = conta(TipoUsuario.TECNICO, 2L);
        var resposta = mvc.perform(post("/chamados").header("Authorization", dono)
                .contentType("application/json").content("""
                {"titulo":"Rede","descricao":"Sem sinal","local":"Lab","categoriaId":1}
                """)).andExpect(status().isCreated()).andReturn().getResponse();
        long id = new JsonMapper().readTree(resposta.getContentAsString()).get("id").asLong();
        mvc.perform(get("/chamados/{id}", id).header("Authorization", outro))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.status").value(403));
        mvc.perform(patch("/chamados/{id}/assumir", id).header("Authorization", tecnico))
                .andExpect(status().isForbidden());
        mvc.perform(get("/chamados").header("Authorization", outro))
                .andExpect(status().isOk()).andExpect(jsonPath("$.content").isEmpty());
    }
}
