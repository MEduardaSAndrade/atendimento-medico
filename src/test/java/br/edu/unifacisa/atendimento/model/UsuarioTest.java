package br.edu.unifacisa.atendimento.model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** RN01 e polimorfismo das subclasses de Usuario. */
class UsuarioTest {

    @Test
    @DisplayName("RN01: e-mail é guardado em minúsculas")
    void emailEmMinusculas() {
        Usuario u = new Secretaria("Ana", "  Ana.Silva@Clinica.COM ", "senha123");
        assertEquals("ana.silva@clinica.com", u.getEmail());
    }

    @Test
    @DisplayName("RN01: senha com menos de 6 caracteres é recusada")
    void senhaCurta() {
        assertThrows(IllegalArgumentException.class, () -> new Secretaria("Ana", "ana@c.com", "12345"));
    }

    @Test
    @DisplayName("RN01: nome obrigatório e e-mail válido")
    void nomeEEmail() {
        assertThrows(IllegalArgumentException.class, () -> new Secretaria(" ", "ana@c.com", "senha123"));
        assertThrows(IllegalArgumentException.class, () -> new Secretaria("Ana", "ana.c.com", "senha123"));
    }

    @Test
    @DisplayName("CPF aceita pontuação e guarda só os 11 dígitos")
    void cpfNormalizado() {
        Paciente p = new Paciente("Rui", "rui@c.com", "senha123", "123.456.789-09", null);
        assertEquals("12345678909", p.getCpf());
        assertThrows(IllegalArgumentException.class, () -> p.setCpf("1234"));
    }

    @Test
    @DisplayName("Polimorfismo: cada subclasse devolve o próprio perfil")
    void perfilPolimorfico() {
        List<Usuario> lista = List.of(
                new Medico("Dr. A", "a@c.com", "senha123", "CRM 1", "Clínica"),
                new Secretaria("B", "b@c.com", "senha123"),
                new Paciente("C", "c@c.com", "senha123", "12345678909", null));
        assertEquals(List.of(Perfil.MEDICO, Perfil.SECRETARIA, Perfil.PACIENTE),
                lista.stream().map(Usuario::getPerfil).toList());
    }

    @Test
    @DisplayName("Enums convertem de/para o texto do banco")
    void conversaoEnums() {
        assertEquals(Perfil.SECRETARIA, Perfil.fromBanco("secretaria"));
        assertEquals("cancelada", StatusConsulta.CANCELADA.getValorBanco());
        assertThrows(IllegalArgumentException.class, () -> Perfil.fromBanco("admin"));
    }
}
