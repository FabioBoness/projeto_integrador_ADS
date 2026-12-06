package com.unoesc.analisecredito.controller;

import io.swagger.v3.oas.annotations.Hidden;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ResponseBody;

import java.time.LocalDateTime;
import java.util.Map;

/**
 * Serve a interface web do Sistema de Análise e Risco de Crédito na rota raiz
 * e expõe um endpoint leve de verificação de status da API.
 */
@Controller
public class HomeController {

    @Hidden
    @GetMapping("/")
    public String home() {
        return "forward:/index.html";
    }

    @Hidden
    @GetMapping("/api/status")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> status() {
        return ResponseEntity.ok(Map.of(
            "aplicacao", "Sistema de Análise e Risco de Crédito API",
            "status", "ONLINE",
            "interfaceWeb", "/",
            "documentacaoSwagger", "/swagger-ui/index.html",
            "timestamp", LocalDateTime.now()
        ));
    }
}
