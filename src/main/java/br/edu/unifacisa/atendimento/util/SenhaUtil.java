package br.edu.unifacisa.atendimento.util;

import br.edu.unifacisa.atendimento.model.Usuario;
import org.mindrot.jbcrypt.BCrypt;

import java.util.regex.Pattern;

/**
 * Hash de senhas com BCrypt (biblioteca jBCrypt, custo 10) - regra RN07.
 *
 * O formato gerado ($2a$10$...) é aceito pelo bcryptjs da API REST, então um
 * usuário cadastrado pelo Java consegue entrar no sistema web. Hashes gerados
 * pelo bcryptjs com prefixo $2b$ também são aceitos na verificação.
 */
public final class SenhaUtil {

    public static final int CUSTO = 10;
    private static final Pattern FORMATO_HASH =
            Pattern.compile("^\\$2[aby]\\$\\d{2}\\$[./A-Za-z0-9]{53}$");

    private SenhaUtil() {
    }

    /** Gera o hash BCrypt de uma senha em texto (mínimo de 6 caracteres - RN01). */
    public static String gerarHash(String senhaPura) {
        if (senhaPura == null || senhaPura.length() < Usuario.TAMANHO_MINIMO_SENHA) {
            throw new IllegalArgumentException(
                    "A senha deve ter no mínimo " + Usuario.TAMANHO_MINIMO_SENHA + " caracteres.");
        }
        return BCrypt.hashpw(senhaPura, BCrypt.gensalt(CUSTO));
    }

    /** Indica se o texto já está no formato de um hash BCrypt. */
    public static boolean ehHash(String valor) {
        return valor != null && FORMATO_HASH.matcher(valor).matches();
    }

    /** Confere uma senha em texto com o hash gravado no banco. */
    public static boolean verificar(String senhaPura, String hash) {
        if (senhaPura == null || !ehHash(hash)) {
            return false;
        }
        // $2b$ e $2y$ usam o mesmo algoritmo do $2a$; o jBCrypt só conhece o $2a$.
        String compativel = "$2a$" + hash.substring(4);
        return BCrypt.checkpw(senhaPura, compativel);
    }
}
