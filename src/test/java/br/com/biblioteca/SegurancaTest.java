package br.com.biblioteca;

import br.com.biblioteca.domain.enums.Perfil;
import br.com.biblioteca.infrastructure.security.UsuarioAutenticado;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SegurancaTest {

    private static final UsuarioAutenticado BIBLIOTECARIO =
            new UsuarioAutenticado(1L, "bibliotecario@email.com", "x", Perfil.BIBLIOTECARIO);
    private static final UsuarioAutenticado ALUNO =
            new UsuarioAutenticado(2L, "aluno@email.com", "x", Perfil.USUARIO);

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper objectMapper;

    private static String livro(String isbn) {
        return "{\"titulo\":\"Livro\",\"autor\":\"Autor\",\"isbn\":\"" + isbn + "\"}";
    }

    @Test
    @DisplayName("sem credenciais a API responde 401")
    void semCredenciais() throws Exception {
        mvc.perform(get("/livros")).andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("documentação e health check são públicos")
    void rotasPublicas() throws Exception {
        mvc.perform(get("/v3/api-docs")).andExpect(status().isOk());
        mvc.perform(get("/actuator/health")).andExpect(status().isOk());
    }

    @Test
    @DisplayName("USUARIO consulta livros")
    void usuarioConsultaLivros() throws Exception {
        mvc.perform(get("/livros").with(user(ALUNO))).andExpect(status().isOk());
    }

    @Test
    @DisplayName("USUARIO não cadastra livro (403) e BIBLIOTECARIO cadastra (201)")
    void cadastroDeLivroSoParaBibliotecario() throws Exception {
        mvc.perform(post("/livros").with(user(ALUNO))
                        .contentType(MediaType.APPLICATION_JSON).content(livro("9780000000001")))
                .andExpect(status().isForbidden());

        mvc.perform(post("/livros").with(user(BIBLIOTECARIO))
                        .contentType(MediaType.APPLICATION_JSON).content(livro("9780000000002")))
                .andExpect(status().isCreated());
    }

    @Test
    @DisplayName("relatórios são só do BIBLIOTECARIO")
    void relatoriosSoParaBibliotecario() throws Exception {
        mvc.perform(get("/relatorios/emprestimos-ativos").with(user(ALUNO))).andExpect(status().isForbidden());
        mvc.perform(get("/relatorios/emprestimos-ativos").with(user(BIBLIOTECARIO))).andExpect(status().isOk());
    }

    @Test
    @DisplayName("USUARIO não vê o cadastro de outro usuário")
    void naoVeCadastroDeOutro() throws Exception {
        mvc.perform(get("/usuarios/99").with(user(ALUNO))).andExpect(status().isForbidden());
        mvc.perform(get("/usuarios/99/emprestimos").with(user(ALUNO))).andExpect(status().isForbidden());
        mvc.perform(get("/usuarios/99/reservas").with(user(ALUNO))).andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("USUARIO passa pela autorização ao consultar o próprio id")
    void veOProprioCadastro() throws Exception {
        mvc.perform(get("/usuarios/2").with(user(ALUNO))).andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("USUARIO não empresta nem reserva em nome de outro")
    void naoEmprestaEmNomeDeOutro() throws Exception {
        String corpo = "{\"livroId\":1,\"usuarioId\":99}";
        mvc.perform(post("/emprestimos").with(user(ALUNO)).contentType(MediaType.APPLICATION_JSON).content(corpo))
                .andExpect(status().isForbidden());
        mvc.perform(post("/reservas").with(user(ALUNO)).contentType(MediaType.APPLICATION_JSON).content(corpo))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("devolução e cancelamento de reserva são do BIBLIOTECARIO")
    void devolucaoESoDoBibliotecario() throws Exception {
        mvc.perform(put("/emprestimos/1/devolucao").with(user(ALUNO))).andExpect(status().isForbidden());
        mvc.perform(put("/reservas/1/cancelamento").with(user(ALUNO))).andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("usuário cadastrado faz login com e-mail e senha e a senha nunca é devolvida")
    void loginComSenhaCadastrada() throws Exception {
        String corpo = "{\"nome\":\"Ana Lima\",\"email\":\"ana.lima@email.com\",\"senha\":\"segredo123\"}";

        MvcResult criado = mvc.perform(post("/usuarios").with(user(BIBLIOTECARIO))
                        .contentType(MediaType.APPLICATION_JSON).content(corpo))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.perfil").value("USUARIO"))
                .andExpect(jsonPath("$.senha").doesNotExist())
                .andReturn();
        long id = objectMapper.readTree(criado.getResponse().getContentAsString()).get("id").asLong();

        mvc.perform(get("/usuarios/" + id).with(httpBasic("ana.lima@email.com", "segredo123")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("ana.lima@email.com"));

        mvc.perform(get("/usuarios/" + id).with(httpBasic("ana.lima@email.com", "senha-errada")))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("cadastro de usuário exige senha")
    void cadastroExigeSenha() throws Exception {
        mvc.perform(post("/usuarios").with(user(BIBLIOTECARIO))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":\"Sem Senha\",\"email\":\"sem.senha@email.com\"}"))
                .andExpect(status().isBadRequest());
    }
}
