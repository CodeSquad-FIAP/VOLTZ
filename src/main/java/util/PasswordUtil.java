package util;

import org.mindrot.jbcrypt.BCrypt;

/**
 * Hash e verificação de senhas com BCrypt.
 *
 * <p>As senhas nunca são gravadas em texto claro: {@link #hash(String)} gera
 * {@code $2a$} (jbcrypt 0.4) e é idempotente — passar um hash já gerado devolve
 * o mesmo valor, então o mesmo método serve para INSERT e UPDATE.</p>
 */
public final class PasswordUtil {

    /** Custo do BCrypt: 10 ≈ 100 ms por verificação no hardware da equipe. */
    private static final int CUSTO = 10;

    private PasswordUtil() {
    }

    /** Gera o hash BCrypt. Se a entrada já for um hash, devolve sem re-hashear. */
    public static String hash(String senhaPlana) {
        if (senhaPlana == null || senhaPlana.isEmpty()) {
            throw new IllegalArgumentException("Senha não pode ser vazia");
        }
        if (isHash(senhaPlana)) {
            return senhaPlana;
        }
        return BCrypt.hashpw(senhaPlana, BCrypt.gensalt(CUSTO));
    }

    /** Confere a senha contra o hash gravado. Hash inválido ou legado → false (falha fechada). */
    public static boolean verify(String senhaPlana, String hashArmazenado) {
        if (senhaPlana == null || !isHash(hashArmazenado)) {
            return false;
        }
        try {
            return BCrypt.checkpw(senhaPlana, hashArmazenado);
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    /** true para hashes BCrypt completos ($2a$/$2b$/$2y$, custo de 2 dígitos). */
    public static boolean isHash(String valor) {
        if (valor == null || valor.length() != 60) {
            return false;
        }
        String prefixo = valor.substring(0, 4);
        boolean prefixoOk = prefixo.equals("$2a$") || prefixo.equals("$2b$") || prefixo.equals("$2y$");
        if (!prefixoOk) {
            return false;
        }
        return Character.isDigit(valor.charAt(4)) && Character.isDigit(valor.charAt(5)) && valor.charAt(6) == '$';
    }
}
