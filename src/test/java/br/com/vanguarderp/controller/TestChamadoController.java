package br.com.vanguarderp.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.util.Map;

import org.junit.jupiter.api.Test;

import br.com.vanguarderp.enums.StatusChamado;
import br.com.vanguarderp.model.Chamado;

public class TestChamadoController extends BaseControllerTest {

	private static final String URL = "/api/chamado";

	private Map<String, Object> chamadoValido() {
		return mapa("titulo", "Erro ao emitir nota " + sufixo(), "descricao", "Ao clicar em emitir nada acontece",
				"tipoChamado", "BUG", "prioridade", "ALTA", "atendenteId", ADMIN_ID, "clienteId", usuarioComum().getId());
	}

	private Map<String, Object> atualizacao(Chamado chamado, String status) {
		Map<String, Object> body = chamadoValido();
		body.put("id", chamado.getId());
		body.put("status", status);
		return body;
	}

	@Test
	public void cadastrarSempreAbreComoAbertoEComUsuarioLogado() throws Exception {
		Map<String, Object> body = chamadoValido();
		body.put("status", "FECHADO");

		postJson(URL + "/cadastrar", body)
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.id").isNumber())
				.andExpect(jsonPath("$.status").value("ABERTO"))
				.andExpect(jsonPath("$.tipoChamado").value("BUG"))
				.andExpect(jsonPath("$.prioridade").value("ALTA"))
				.andExpect(jsonPath("$.dataAbertura").value(LocalDate.now().toString()))
				.andExpect(jsonPath("$.dataFechamento").doesNotExist())
				.andExpect(jsonPath("$.usuarioAberturaId").value(ADMIN_ID))
				.andExpect(jsonPath("$.clienteId").value(usuarioComum().getId()));
	}

	@Test
	public void cadastrarSemCamposObrigatoriosRetorna400() throws Exception {
		postJson(URL + "/cadastrar", mapa("titulo", "Só título"))
				.andExpect(status().isBadRequest());
	}

	@Test
	public void cadastrarAtendenteInexistenteRetorna400() throws Exception {
		Map<String, Object> body = chamadoValido();
		body.put("atendenteId", ID_INEXISTENTE);

		postJson(URL + "/cadastrar", body)
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Atendente não encontrado para a empresa logada."));
	}

	@Test
	public void cadastrarPrioridadeInvalidaRetorna400() throws Exception {
		Map<String, Object> body = chamadoValido();
		body.put("prioridade", "URGENTISSIMA");

		postJson(URL + "/cadastrar", body)
				.andExpect(status().isBadRequest());
	}

	@Test
	public void resolverRegistraFechamentoEReabrirLimpa() throws Exception {
		Chamado chamado = criarChamado(StatusChamado.EM_ATENDIMENTO);

		postJson(URL + "/atualizar", atualizacao(chamado, "RESOLVIDO"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("RESOLVIDO"))
				.andExpect(jsonPath("$.dataFechamento").value(LocalDate.now().toString()))
				.andExpect(jsonPath("$.usuarioFechamentoId").value(ADMIN_ID));

		postJson(URL + "/atualizar", atualizacao(chamado, "EM_ATENDIMENTO"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("EM_ATENDIMENTO"))
				.andExpect(jsonPath("$.dataFechamento").doesNotExist())
				.andExpect(jsonPath("$.usuarioFechamentoId").doesNotExist());
	}

	@Test
	public void atualizarChamadoFechadoRetorna400() throws Exception {
		Chamado chamado = criarChamado(StatusChamado.FECHADO);

		postJson(URL + "/atualizar", atualizacao(chamado, "ABERTO"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Chamado fechado ou cancelado não pode ser alterado."));
	}

	@Test
	public void atualizarSemIdRetorna400() throws Exception {
		postJson(URL + "/atualizar", chamadoValido())
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Informe o id do chamado que será atualizado."));
	}

	@Test
	public void consultas() throws Exception {
		long antes = chamadoRepository.total(EMPRESA_ID);
		Chamado chamado = criarChamado(StatusChamado.ABERTO);

		getUrl(URL + "/buscarPorId/" + chamado.getId())
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.titulo").value(chamado.getTitulo()));

		getUrl(URL + "/buscarPorTitulo", "titulo", chamado.getTitulo().toUpperCase())
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(1));

		getUrl(URL + "/listar")
				.andExpect(jsonPath("$[?(@.id == " + chamado.getId() + ")]").exists());

		getUrl(URL + "/paginado", "size", "1")
				.andExpect(jsonPath("$[0].id").value(chamado.getId()));

		getUrl(URL + "/paginado", "sort", "prioridade", "direction", "asc")
				.andExpect(status().isOk());

		getUrl(URL + "/total")
				.andExpect(jsonPath("$").value(antes + 1));
	}

	@Test
	public void buscarPorIdInexistenteRetorna400() throws Exception {
		getUrl(URL + "/buscarPorId/" + ID_INEXISTENTE)
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Chamado não encontrado para a empresa logada."));
	}

	@Test
	public void deletarApagaAsMensagensJunto() throws Exception {
		Chamado chamado = criarChamado(StatusChamado.ABERTO);
		criarMensagem(chamado, "primeira");
		criarMensagem(chamado, "segunda");

		deleteUrl(URL + "/deletarPorId/" + chamado.getId())
				.andExpect(status().isOk());

		assertFalse(chamadoRepository.existePorId(chamado.getId(), EMPRESA_ID));
		assertEquals(0, mensagemRepository.countByChamado(chamado.getId(), EMPRESA_ID));
	}

	@Test
	public void deletarComoUsuarioComumRetorna403() throws Exception {
		Chamado chamado = criarChamado(StatusChamado.ABERTO);
		autenticarComoUsuarioComum();

		deleteUrl(URL + "/deletarPorId/" + chamado.getId())
				.andExpect(status().isForbidden());
	}

	@Test
	public void deletarInexistenteRetorna400() throws Exception {
		deleteUrl(URL + "/deletarPorId/" + ID_INEXISTENTE)
				.andExpect(status().isBadRequest());
	}
}
