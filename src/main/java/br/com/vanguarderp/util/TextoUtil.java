package br.com.vanguarderp.util;

public final class TextoUtil {

	private TextoUtil() {
	}

	public static String textoOuNull(String valor) {
		if (valor == null || valor.isBlank()) {
			return null;
		}
		return valor.trim();
	}

	public static String trim(String valor) {
		return valor == null ? null : valor.trim();
	}
}
