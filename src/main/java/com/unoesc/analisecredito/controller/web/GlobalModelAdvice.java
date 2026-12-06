package com.unoesc.analisecredito.controller.web;

import com.unoesc.analisecredito.config.AuthInterceptor;
import com.unoesc.analisecredito.domain.entity.Usuario;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

/**
 * Injeta o usuário autenticado e o caminho atual em todos os templates Thymeleaf.
 */
@ControllerAdvice(basePackages = "com.unoesc.analisecredito.controller.web")
public class GlobalModelAdvice {

    @ModelAttribute("currentUser")
    public Usuario currentUser(HttpServletRequest request) {
        return (Usuario) request.getAttribute(AuthInterceptor.REQ_CURRENT_USER);
    }

    @ModelAttribute("currentUri")
    public String currentUri(HttpServletRequest request) {
        return request.getRequestURI();
    }
}
