package com.unoesc.analisecredito.service;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.Base64;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Testes unitários do {@link PasswordService}, cobrindo tanto o hash nativo
 * quanto a compatibilidade com hashes PBKDF2-SHA256 exportados do Django.
 */
class PasswordServiceTest {

    private final PasswordService passwordService = new PasswordService();

    @Test
    @DisplayName("Deve gerar e validar hash nativo PBKDF2WithHmacSHA256")
    void deveGerarEValidarHashNativo() {
        String hash = passwordService.hash("123456");

        assertThat(passwordService.matches("123456", hash)).isTrue();
        assertThat(passwordService.matches("senhaErrada", hash)).isFalse();
    }

    @Test
    @DisplayName("Deve validar hashes no formato pbkdf2_sha256 do Django mantendo senhas originais")
    void deveValidarHashNoFormatoDjango() throws Exception {
        String salt = "djangoTestSalt123456";
        int iterations = 10000;
        PBEKeySpec spec = new PBEKeySpec("minhaSenha@2026".toCharArray(), salt.getBytes(StandardCharsets.UTF_8), iterations, 256);
        byte[] derived = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
        String djangoHash = "pbkdf2_sha256$" + iterations + "$" + salt + "$" + Base64.getEncoder().encodeToString(derived);

        assertThat(passwordService.matches("minhaSenha@2026", djangoHash)).isTrue();
        assertThat(passwordService.matches("outraSenha", djangoHash)).isFalse();
    }
}
