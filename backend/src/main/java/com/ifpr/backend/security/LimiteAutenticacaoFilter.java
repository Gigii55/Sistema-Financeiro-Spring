package com.ifpr.backend.security;

import java.io.IOException;
import java.time.Duration;
import java.util.HashMap;
import java.util.Map;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.util.UrlPathHelper;

public class LimiteAutenticacaoFilter extends OncePerRequestFilter {

    private static final long JANELA = Duration.ofMinutes(15).toNanos();
    private static final int MAX_ORIGENS_POR_ROTA = 10_000;
    private final Map<String, Map<String, Janela>> origensPorRota = Map.of(
            "/usuarios/login", new HashMap<>(),
            "/recuperacao-senha/solicitar", new HashMap<>(),
            "/recuperacao-senha/redefinir", new HashMap<>());

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String rota = UrlPathHelper.defaultInstance.getPathWithinApplication(request);
        if ("POST".equals(request.getMethod()) && origensPorRota.containsKey(rota)) {
            int limite = "/recuperacao-senha/solicitar".equals(rota) ? 5 : 10;
            long espera = registrar(origensPorRota.get(rota), request.getRemoteAddr(), limite);
            if (espera > 0) {
                response.setStatus(429);
                response.setHeader("Retry-After", Long.toString(espera));
                response.setHeader("Cache-Control", "no-store");
                response.setContentType("application/json");
                response.getWriter().write("{\"mensagem\":\"Muitas tentativas. Tente novamente mais tarde.\"}");
                return;
            }
        }
        chain.doFilter(request, response);
    }

    private long registrar(Map<String, Janela> origens, String origem, int limite) {
        synchronized (origens) {
            long agora = System.nanoTime();
            Janela janela = origens.get(origem);
            if (janela == null || agora - janela.inicio >= JANELA) {
                if (origens.size() >= MAX_ORIGENS_POR_ROTA) {
                    origens.values().removeIf(item -> agora - item.inicio >= JANELA);
                    if (origens.size() >= MAX_ORIGENS_POR_ROTA) {
                        return 1;
                    }
                }
                janela = new Janela(agora);
                origens.put(origem, janela);
            }
            if (janela.total >= limite) {
                return Duration.ofNanos(JANELA - (agora - janela.inicio)).toSeconds() + 1;
            }
            janela.total++;
            return 0;
        }
    }

    private static class Janela {
        private final long inicio;
        private int total;

        Janela(long inicio) {
            this.inicio = inicio;
        }
    }
}
