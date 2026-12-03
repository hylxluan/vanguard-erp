package br.com.vanguarderp.util;

import java.util.Map;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import br.com.vanguarderp.exceptions.MsgApiException;

public final class PaginacaoUtil {

	public static final int TAMANHO_MAXIMO_PAGINA = 100;

	private PaginacaoUtil() {
	}

	public static Pageable criarPageable(int page, int size, String sort, String direction,
										 Map<String, String> camposOrdenacao, String camposPermitidos) {
		if (page < 0) {
			throw new MsgApiException("A página deve ser maior ou igual a 0.");
		}

		if (size < 1 || size > TAMANHO_MAXIMO_PAGINA) {
			throw new MsgApiException("O tamanho da página deve estar entre 1 e " + TAMANHO_MAXIMO_PAGINA + ".");
		}

		String campoOrdenacao = camposOrdenacao.get(sort);
		if (campoOrdenacao == null) {
			throw new MsgApiException("Campo de ordenação inválido: " + sort + ". Use: " + camposPermitidos + ".");
		}

		Sort.Direction sortDirection;
		if ("asc".equalsIgnoreCase(direction)) {
			sortDirection = Sort.Direction.ASC;
		} else if ("desc".equalsIgnoreCase(direction)) {
			sortDirection = Sort.Direction.DESC;
		} else {
			throw new MsgApiException("Direção de ordenação inválida: " + direction + ". Use asc ou desc.");
		}

		return PageRequest.of(page, size, Sort.by(sortDirection, campoOrdenacao));
	}
}
