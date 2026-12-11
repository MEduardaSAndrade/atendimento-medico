package br.edu.unifacisa.atendimento.service;

import br.edu.unifacisa.atendimento.dao.ConsultaDAO;
import br.edu.unifacisa.atendimento.dao.UsuarioDAO;
import br.edu.unifacisa.atendimento.exception.RegraNegocioException;
import br.edu.unifacisa.atendimento.model.Paciente;
import br.edu.unifacisa.atendimento.model.Perfil;
import br.edu.unifacisa.atendimento.model.Usuario;
import br.edu.unifacisa.atendimento.util.SenhaUtil;

import java.util.List;
import java.util.Optional;

/**
 * Casos de uso de usuários (RF05). Completa a RN01 com as verificações que
 * dependem do banco (e-mail e CPF únicos) antes de chamar o UsuarioDAO.
 */
public class UsuarioService {

    private final UsuarioDAO usuarioDAO;
    private final ConsultaDAO consultaDAO;

    public UsuarioService() {
        this(new UsuarioDAO(), new ConsultaDAO());
    }

    public UsuarioService(UsuarioDAO usuarioDAO, ConsultaDAO consultaDAO) {
        this.usuarioDAO = usuarioDAO;
        this.consultaDAO = consultaDAO;
    }

    /** Cadastra o usuário; a senha é gravada como hash BCrypt pelo DAO (RN07). */
    public Usuario cadastrar(Usuario u) {
        verificarUnicidade(u);
        return usuarioDAO.inserir(u);
    }

    public void atualizar(Usuario u) {
        buscarObrigatorio(u.getId());
        verificarUnicidade(u);
        usuarioDAO.atualizar(u);
    }

    public void alterarSenha(int id, String novaSenha) {
        buscarObrigatorio(id);
        usuarioDAO.alterarSenha(id, novaSenha);
    }

    /** Não exclui quem tem consultas: o histórico médico precisa ser preservado. */
    public void excluir(int id) {
        Usuario u = buscarObrigatorio(id);
        int qtd = consultaDAO.contarPorUsuario(id);
        if (qtd > 0) {
            throw new RegraNegocioException("Não é possível excluir " + u.getNome()
                    + ": há " + qtd + " consulta(s) vinculada(s).");
        }
        usuarioDAO.excluir(id);
    }

    /** Confere e-mail e senha com o hash BCrypt gravado (mesmo login da API REST). */
    public Usuario autenticar(String email, String senha) {
        return usuarioDAO.buscarPorEmail(email)
                .filter(u -> SenhaUtil.verificar(senha, u.getSenha()))
                .orElseThrow(() -> new RegraNegocioException("E-mail ou senha inválidos."));
    }

    public Usuario buscarObrigatorio(int id) {
        return usuarioDAO.buscarPorId(id)
                .orElseThrow(() -> new RegraNegocioException("Usuário #" + id + " não encontrado."));
    }

    public Optional<Usuario> buscarPorEmail(String email) {
        return usuarioDAO.buscarPorEmail(email);
    }

    public List<Usuario> listarTodos() {
        return usuarioDAO.listarTodos();
    }

    public List<Usuario> listarPorPerfil(Perfil perfil) {
        return usuarioDAO.listarPorPerfil(perfil);
    }

    private void verificarUnicidade(Usuario u) {
        usuarioDAO.buscarPorEmail(u.getEmail())
                .filter(outro -> outro.getId() != u.getId())
                .ifPresent(outro -> {
                    throw new RegraNegocioException("O e-mail " + u.getEmail() + " já está cadastrado.");
                });
        if (u instanceof Paciente p && p.getCpf() != null) {
            usuarioDAO.buscarPorCpf(p.getCpf())
                    .filter(outro -> outro.getId() != u.getId())
                    .ifPresent(outro -> {
                        throw new RegraNegocioException("O CPF " + p.getCpfFormatado() + " já está cadastrado.");
                    });
        }
    }
}
