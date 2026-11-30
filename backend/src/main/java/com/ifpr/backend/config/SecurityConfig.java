package com.ifpr.backend.config;

import com.ifpr.backend.security.JwtAuthenticationFilter;
import com.ifpr.backend.service.AutenticacaoService;
import jakarta.servlet.DispatcherType;
import org.springframework.context.annotation.Bean;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import com.ifpr.backend.repository.UsuarioRepository;

@Configuration
public class SecurityConfig {

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

   @Bean
SecurityFilterChain securityFilterChain(
    HttpSecurity http,
    AutenticacaoService autenticacao,
    UsuarioRepository usuarioRepository) throws Exception {
        return http.cors(Customizer.withDefaults())
                .csrf(csrf -> csrf.disable())
                .logout(logout -> logout.disable())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .exceptionHandling(errors -> errors.authenticationEntryPoint(
                        (request, response, exception) -> response.setStatus(401)))
                .authorizeHttpRequests(auth -> auth
                        .dispatcherTypeMatchers(DispatcherType.ERROR, DispatcherType.ASYNC).permitAll()
                        .requestMatchers(HttpMethod.POST, 
                        "/usuarios",
                         "/usuarios/login",
                        "/usuarios/logout", 
                        "/usuarios/refresh",
                        "/recuperacao-senha/solicitar", 
                        "/recuperacao-senha/redefinir"
                        ).permitAll()
                        .requestMatchers(HttpMethod.GET, "/usuarios").hasRole("ADMIN")
                        .anyRequest().authenticated())
                        .addFilterBefore(
                                        new JwtAuthenticationFilter(autenticacao, usuarioRepository),
                                                 UsernamePasswordAuthenticationFilter.class)
                        .build();
    }
}
