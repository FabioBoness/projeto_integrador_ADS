package com.unoesc.analisecredito.config;

import com.unoesc.analisecredito.domain.entity.Usuario;
import com.unoesc.analisecredito.repository.UsuarioRepository;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

/**
 * Interceptador de sessão para proteger as rotas web HTML do sistema,
 * mantendo abertas a API REST ({@code /api/**}), o Swagger UI ({@code /swagger-ui/**})
 * e os endpoints de saúde ({@code /actuator/**}).
 */
@Component
public class AuthInterceptor implements HandlerInterceptor {

    public static final String SESSION_USER_ID = "LOGGED_USER_ID";
    public static final String REQ_CURRENT_USER = "currentUser";

    private final UsuarioRepository usuarioRepository;

    public AuthInterceptor(UsuarioRepository usuarioRepository) {
        this.usuarioRepository = usuarioRepository;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        String uri = request.getRequestURI();

        // Permite rotas públicas (login, logout, API REST, Swagger, Actuator e arquivos estáticos)
        if (uri.startsWith("/login")
                || uri.startsWith("/logout")
                || uri.startsWith("/api/")
                || uri.startsWith("/swagger-ui")
                || uri.startsWith("/v3/api-docs")
                || uri.startsWith("/actuator")
                || uri.startsWith("/css/")
                || uri.startsWith("/js/")
                || uri.startsWith("/error")
                || uri.equals("/favicon.ico")) {
            return true;
        }

        HttpSession session = request.getSession(false);
        Long userId = session != null ? (Long) session.getAttribute(SESSION_USER_ID) : null;

        if (userId != null) {
            Usuario usuario = usuarioRepository.findWithAgenciasById(userId).orElse(null);
            if (usuario != null && Boolean.TRUE.equals(usuario.getActive())) {
                request.setAttribute(REQ_CURRENT_USER, usuario);
                return true;
            }
            if (session != null) {
                session.invalidate();
            }
        }

        String next = uri + (request.getQueryString() != null ? "?" + request.getQueryString() : "");
        response.sendRedirect("/login?next=" + URLEncoder.encode(next, StandardCharsets.UTF_8));
        return false;
    }
}
