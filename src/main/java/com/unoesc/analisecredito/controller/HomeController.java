package com.unoesc.analisecredito.controller;

import io.swagger.v3.oas.annotations.Hidden;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ResponseBody;

import java.time.LocalDateTime;
import java.util.Map;

/**
 * Redireciona a rota raiz para a interface interativa do Swagger UI
 * e expõe um endpoint leve de verificação de status da API.
 */
@Controller
public class HomeController {

    @Hidden
    @GetMapping("/")
    public String redirecionarParaSwagger() {
        return "redirect:/swagger-ui/index.html";
    }

    @Hidden
    @GetMapping("/api/status")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> status() {
        return ResponseEntity.ok(Map.of(
            "aplicacao", "Sistema de Análise e Risco de Crédito API",
            "status", "ONLINE",
            "documentacao", "/swagger-ui/index.html",
            "timestamp", LocalDateTime.now()
        ));
    }
}
