package br.com.biblioteca.application.usecase;

import br.com.biblioteca.application.dto.CadastrarUsuarioRequest;
import br.com.biblioteca.application.dto.UsuarioResponse;
import br.com.biblioteca.application.port.CodificadorDeSenha;
import br.com.biblioteca.domain.entity.Usuario;
import br.com.biblioteca.domain.enums.Perfil;
import br.com.biblioteca.domain.repository.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CadastrarUsuarioUseCaseTest {

    @Mock UsuarioRepository usuarioRepository;
    @Mock CodificadorDeSenha codificadorDeSenha;

    private CadastrarUsuarioUseCase useCase;

    @BeforeEach
    void setUp() {
        useCase = new CadastrarUsuarioUseCase(usuarioRepository, codificadorDeSenha);
        when(codificadorDeSenha.codificar("segredo123")).thenReturn("hash-codificado");
        when(usuarioRepository.salvar(any(Usuario.class))).thenAnswer(i -> {
            Usuario u = i.getArgument(0);
            return new Usuario(5L, u.getNome(), u.getEmail(), u.getSenha(), u.getPerfil());
        });
    }

    @Test
    @DisplayName("grava a senha codificada, nunca a senha em texto puro")
    void gravaSenhaCodificada() {
        useCase.executar(new CadastrarUsuarioRequest("Maria Silva", "maria@email.com", "segredo123", null));

        ArgumentCaptor<Usuario> captor = ArgumentCaptor.forClass(Usuario.class);
        verify(usuarioRepository).salvar(captor.capture());
        assertThat(captor.getValue().getSenha()).isEqualTo("hash-codificado");
    }

    @Test
    @DisplayName("sem perfil informado, o usuário é criado como USUARIO")
    void perfilPadraoEUsuario() {
        UsuarioResponse response = useCase.executar(
                new CadastrarUsuarioRequest("Maria Silva", "maria@email.com", "segredo123", null));

        assertThat(response.perfil()).isEqualTo(Perfil.USUARIO);
        assertThat(response.id()).isEqualTo(5L);
    }

    @Test
    @DisplayName("respeita o perfil BIBLIOTECARIO quando informado")
    void respeitaPerfilInformado() {
        UsuarioResponse response = useCase.executar(
                new CadastrarUsuarioRequest("Carlos Souza", "carlos@email.com", "segredo123", Perfil.BIBLIOTECARIO));

        assertThat(response.perfil()).isEqualTo(Perfil.BIBLIOTECARIO);
    }
}
