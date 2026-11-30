package br.com.biblioteca.infrastructure.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    private static final String BIBLIOTECARIO = "BIBLIOTECARIO";

    @Bean
    SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
                .csrf(csrf -> csrf.disable())
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .httpBasic(Customizer.withDefaults())
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/error", "/actuator/health",
                                "/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs/**").permitAll()
                        .requestMatchers(HttpMethod.GET, "/livros", "/livros/*").authenticated()
                        .requestMatchers("/livros", "/livros/**").hasRole(BIBLIOTECARIO)
                        .requestMatchers(HttpMethod.POST, "/emprestimos", "/reservas").authenticated()
                        .requestMatchers("/emprestimos/**", "/reservas/**").hasRole(BIBLIOTECARIO)
                        .requestMatchers(HttpMethod.GET, "/usuarios/*", "/usuarios/*/emprestimos", "/usuarios/*/reservas")
                        .authenticated()
                        .requestMatchers("/usuarios", "/usuarios/**").hasRole(BIBLIOTECARIO)
                        .requestMatchers("/relatorios/**").hasRole(BIBLIOTECARIO)
                        .anyRequest().authenticated());
        return http.build();
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
