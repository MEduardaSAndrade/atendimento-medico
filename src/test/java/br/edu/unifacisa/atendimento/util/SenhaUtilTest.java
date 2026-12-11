package br.edu.unifacisa.atendimento.util;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** RN07: hash BCrypt compatível com o bcryptjs da API REST. */
class SenhaUtilTest {

    @Test
    @DisplayName("RN07: gera hash $2a$ com custo 10 e confere a senha")
    void geraEConfereHash() {
        String hash = SenhaUtil.gerarHash("minhaSenha");
        assertTrue(hash.startsWith("$2a$10$"));
        assertEquals(60, hash.length());
        assertTrue(SenhaUtil.ehHash(hash));
        assertTrue(SenhaUtil.verificar("minhaSenha", hash));
        assertFalse(SenhaUtil.verificar("outraSenha", hash));
    }

    @Test
    @DisplayName("RN07: o mesmo texto gera hashes diferentes (salt aleatório)")
    void saltAleatorio() {
        assertNotEquals(SenhaUtil.gerarHash("senha123"), SenhaUtil.gerarHash("senha123"));
    }

    @Test
    @DisplayName("RN07: aceita hash $2b$ gerado pelo bcryptjs")
    void aceitaPrefixo2b() {
        String hash2b = "$2b$" + SenhaUtil.gerarHash("senha123").substring(4);
        assertTrue(SenhaUtil.verificar("senha123", hash2b));
    }

    @Test
    @DisplayName("RN01: senha curta não vira hash")
    void senhaCurta() {
        assertThrows(IllegalArgumentException.class, () -> SenhaUtil.gerarHash("123"));
        assertFalse(SenhaUtil.ehHash("senha123"));
    }
}
