package br.edu.unifacisa.atendimento.dao;

import java.util.List;
import java.util.Optional;

/**
 * Contrato genérico de acesso a dados (padrão DAO + generics).
 *
 * @param <T> tipo da entidade persistida
 */
public interface Dao<T> {

    /** Insere o objeto e o devolve com o id gerado pelo banco. */
    T inserir(T obj);

    void atualizar(T obj);

    void excluir(int id);

    Optional<T> buscarPorId(int id);

    List<T> listarTodos();
}
