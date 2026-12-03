package br.com.vanguarderp.util;

import br.com.vanguarderp.model.Usuario;

public final class UsuarioUtil {

	private UsuarioUtil() {
	}

	public static String nomeUsuario(Usuario usuario) {
		if (usuario == null || usuario.getClienteFuncionario() == null || usuario.getClienteFuncionario().getPessoa() == null) {
			return null;
		}
		return usuario.getClienteFuncionario().getPessoa().getNome();
	}
}
