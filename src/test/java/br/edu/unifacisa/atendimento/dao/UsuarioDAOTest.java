package br.edu.unifacisa.atendimento.dao;

import br.edu.unifacisa.atendimento.model.Medico;
import br.edu.unifacisa.atendimento.model.Paciente;
import br.edu.unifacisa.atendimento.model.Perfil;
import br.edu.unifacisa.atendimento.model.Secretaria;
import br.edu.unifacisa.atendimento.model.Usuario;
import br.edu.unifacisa.atendimento.exception.PersistenciaException;
import br.edu.unifacisa.atendimento.util.SenhaUtil;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Teste de integração do UsuarioDAO contra o MySQL. Cada teste cria os
 * próprios usuários (e-mails únicos) e os apaga no final.
 */
class UsuarioDAOTest {

    private final UsuarioDAO dao = new UsuarioDAO();
    private final List<Integer> criados = new ArrayList<>();
    private String sufixo;

    @BeforeEach
    void preparar() {
        BancoDeTeste.exigirBanco();
        sufixo = UUID.randomUUID().toString().substring(0, 8);
    }

    @AfterEach
    void limpar() {
        for (int id : criados) {
            try {
                dao.excluir(id);
            } catch (PersistenciaException ignorada) {
                // já excluído pelo próprio teste
            }
        }
    }

    private <T extends Usuario> T inserir(T u) {
        dao.inserir(u);
        criados.add(u.getId());
        return u;
    }

    private String cpfUnico() {
        return String.format("%011d", Math.abs(UUID.randomUUID().getMostSignificantBits()) % 100_000_000_000L);
    }

    @Test
    @DisplayName("inserir gera id e grava a senha como hash BCrypt (RN07)")
    void inserirComHash() {
        Medico m = inserir(new Medico("Dr. Teste", "dr." + sufixo + "@teste.com", "senha123", "CRM " + sufixo, "Clínica"));
        assertTrue(m.getId() > 0);
        Usuario lido = dao.buscarPorId(m.getId()).orElseThrow();
        assertTrue(lido.getSenha().startsWith("$2a$10$"));
        assertTrue(SenhaUtil.verificar("senha123", lido.getSenha()));
    }

    @Test
    @DisplayName("buscarPorId devolve a subclasse certa conforme a coluna perfil")
    void criaSubclasseCerta() {
        Medico m = inserir(new Medico("Dr. A", "a." + sufixo + "@teste.com", "senha123", "CRM A", "Cardio"));
        Secretaria s = inserir(new Secretaria("Sec B", "b." + sufixo + "@teste.com", "senha123"));
        Paciente p = inserir(new Paciente("Pac C", "c." + sufixo + "@teste.com", "senha123", cpfUnico(), "(83) 9999-0000"));

        Usuario um = dao.buscarPorId(m.getId()).orElseThrow();
        Usuario dois = dao.buscarPorId(s.getId()).orElseThrow();
        Usuario tres = dao.buscarPorId(p.getId()).orElseThrow();

        assertInstanceOf(Medico.class, um);
        assertInstanceOf(Secretaria.class, dois);
        assertInstanceOf(Paciente.class, tres);
        assertEquals("CRM A", ((Medico) um).getCrm());
        assertEquals(p.getCpf(), ((Paciente) tres).getCpf());
    }

    @Test
    @DisplayName("atualizar altera os dados e buscarPorEmail encontra pelo novo e-mail")
    void atualizarEBuscarPorEmail() {
        Paciente p = inserir(new Paciente("Nome Antigo", "antigo." + sufixo + "@teste.com", "senha123", cpfUnico(), null));
        p.setNome("Nome Novo");
        p.setEmail("NOVO." + sufixo + "@Teste.com");
        p.setTelefone("(83) 91234-5678");
        dao.atualizar(p);

        Usuario lido = dao.buscarPorEmail("novo." + sufixo + "@teste.com").orElseThrow();
        assertEquals("Nome Novo", lido.getNome());
        assertEquals("(83) 91234-5678", ((Paciente) lido).getTelefone());
        assertTrue(dao.buscarPorEmail("antigo." + sufixo + "@teste.com").isEmpty());
    }

    @Test
    @DisplayName("alterarSenha grava um novo hash")
    void alterarSenha() {
        Secretaria s = inserir(new Secretaria("Sec", "sec." + sufixo + "@teste.com", "senha123"));
        dao.alterarSenha(s.getId(), "novaSenha9");
        String hash = dao.buscarPorId(s.getId()).orElseThrow().getSenha();
        assertTrue(SenhaUtil.verificar("novaSenha9", hash));
        assertFalse(SenhaUtil.verificar("senha123", hash));
    }

    @Test
    @DisplayName("listarPorPerfil e listarTodos trazem o usuário inserido")
    void listar() {
        Medico m = inserir(new Medico("Dr. Lista", "lista." + sufixo + "@teste.com", "senha123", "CRM L", "Clínica"));
        assertTrue(dao.listarPorPerfil(Perfil.MEDICO).stream().anyMatch(u -> u.getId() == m.getId()));
        assertTrue(dao.listarPorPerfil(Perfil.PACIENTE).stream().noneMatch(u -> u.getId() == m.getId()));
        assertTrue(dao.listarTodos().stream().anyMatch(u -> u.getId() == m.getId()));
    }

    @Test
    @DisplayName("e-mail duplicado vira PersistenciaException sem SQL na mensagem")
    void emailDuplicado() {
        inserir(new Secretaria("Um", "dup." + sufixo + "@teste.com", "senha123"));
        PersistenciaException e = assertThrows(PersistenciaException.class,
                () -> inserir(new Secretaria("Dois", "dup." + sufixo + "@teste.com", "senha123")));
        assertFalse(e.getMessage().toUpperCase().contains("INSERT"));
        assertTrue(e.getMessage().contains("já existe"));
    }

    @Test
    @DisplayName("excluir remove o usuário")
    void excluir() {
        Secretaria s = inserir(new Secretaria("Apagar", "apagar." + sufixo + "@teste.com", "senha123"));
        dao.excluir(s.getId());
        assertTrue(dao.buscarPorId(s.getId()).isEmpty());
    }
}
