package com.ifpr.backend.config;

import com.ifpr.backend.security.JwtAuthenticationFilter;
import com.ifpr.backend.security.LimiteAutenticacaoFilter;
import org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter.ReferrerPolicy;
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
                // Rotas com cookie exigem X-Auth-Request e CORS de origens explícitas.
                .csrf(csrf -> csrf.disable())
                .headers(headers -> headers.referrerPolicy(policy -> policy.policy(ReferrerPolicy.NO_REFERRER)))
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
                        .requestMatchers(HttpMethod.GET, "/swagger-ui.html", "/swagger-ui/**",
                                "/v3/api-docs", "/v3/api-docs/swagger-config", "/v3/api-docs.yaml").permitAll()
                        .requestMatchers(HttpMethod.GET, "/usuarios").hasRole("ADMIN")
                        .anyRequest().authenticated())
                        .addFilterBefore(new LimiteAutenticacaoFilter(), UsernamePasswordAuthenticationFilter.class)
                        .addFilterBefore(
                                        new JwtAuthenticationFilter(autenticacao, usuarioRepository),
                                                 UsernamePasswordAuthenticationFilter.class)
                        .build();
    }
}
