package br.com.biblioteca.infrastructure.security;

import br.com.biblioteca.application.port.CodificadorDeSenha;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class BCryptCodificadorDeSenha implements CodificadorDeSenha {

    private final PasswordEncoder passwordEncoder;

    @Override
    public String codificar(String senhaEmTextoPuro) {
        return passwordEncoder.encode(senhaEmTextoPuro);
    }
}
