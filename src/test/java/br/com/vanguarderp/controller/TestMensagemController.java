package br.com.vanguarderp.controller;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;

import br.com.vanguarderp.enums.StatusChamado;
import br.com.vanguarderp.model.Chamado;
import br.com.vanguarderp.model.Mensagem;

public class TestMensagemController extends BaseControllerTest {

	private static final String URL = "/api/mensagem";

	@Test
	public void cadastrarHerdaAtendenteEClienteDoChamado() throws Exception {
		Chamado chamado = criarChamado(StatusChamado.ABERTO);

		postJson(URL + "/cadastrar", mapa("chamadoId", chamado.getId(), "conteudo", "  Olá, pode verificar?  "))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.id").isNumber())
				.andExpect(jsonPath("$.conteudo").value("Olá, pode verificar?"))
				.andExpect(jsonPath("$.lida").value(false))
				.andExpect(jsonPath("$.dataEnvio").isNotEmpty())
				.andExpect(jsonPath("$.atendenteId").value(chamado.getAtendente().getId()))
				.andExpect(jsonPath("$.clienteId").value(chamado.getCliente().getId()));
	}

	@Test
	public void cadastrarEmChamadoFechadoRetorna400() throws Exception {
		Chamado chamado = criarChamado(StatusChamado.CANCELADO);

		postJson(URL + "/cadastrar", mapa("chamadoId", chamado.getId(), "conteudo", "Ainda aí?"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Chamado fechado ou cancelado não aceita mensagens."));
	}

	@Test
	public void cadastrarConteudoVazioRetorna400() throws Exception {
		Chamado chamado = criarChamado(StatusChamado.ABERTO);

		postJson(URL + "/cadastrar", mapa("chamadoId", chamado.getId(), "conteudo", " "))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("O conteúdo da mensagem não pode ser vazio!"));
	}

	@Test
	public void cadastrarChamadoInexistenteRetorna400() throws Exception {
		postJson(URL + "/cadastrar", mapa("chamadoId", ID_INEXISTENTE, "conteudo", "Oi"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Chamado não encontrado para a empresa logada."));
	}

	@Test
	public void atualizarConteudoRetorna200() throws Exception {
		Chamado chamado = criarChamado(StatusChamado.ABERTO);
		Mensagem mensagem = criarMensagem(chamado, "texto antigo");

		postJson(URL + "/atualizar", mapa("id", mensagem.getId(), "chamadoId", chamado.getId(), "conteudo", "texto corrigido"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.conteudo").value("texto corrigido"));
	}

	@Test
	public void atualizarComChamadoErradoRetorna400() throws Exception {
		Chamado chamado = criarChamado(StatusChamado.ABERTO);
		Mensagem mensagem = criarMensagem(chamado, "texto");
		Chamado outro = criarChamado(StatusChamado.ABERTO);

		postJson(URL + "/atualizar", mapa("id", mensagem.getId(), "chamadoId", outro.getId(), "conteudo", "x"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("A mensagem informada não pertence a este chamado."));
	}

	@Test
	public void marcarComoLidaSaiDasNaoLidas() throws Exception {
		Chamado chamado = criarChamado(StatusChamado.ABERTO);
		Mensagem lida = criarMensagem(chamado, "vai ser lida");
		criarMensagem(chamado, "continua não lida");

		getUrl(URL + "/naoLidasPorChamado/" + chamado.getId())
				.andExpect(jsonPath("$.length()").value(2));

		postJson(URL + "/marcarLida/" + lida.getId(), "")
				.andExpect(status().isOk());

		getUrl(URL + "/naoLidasPorChamado/" + chamado.getId())
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(1));

		getUrl(URL + "/buscarPorId/" + lida.getId())
				.andExpect(jsonPath("$.lida").value(true));
	}

	@Test
	public void marcarLidaInexistenteRetorna400() throws Exception {
		postJson(URL + "/marcarLida/" + ID_INEXISTENTE, "")
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Mensagem não encontrada para a empresa logada."));
	}

	@Test
	public void listarPorChamado() throws Exception {
		Chamado chamado = criarChamado(StatusChamado.ABERTO);
		criarMensagem(chamado, "um");
		criarMensagem(chamado, "dois");
		criarMensagem(criarChamado(StatusChamado.ABERTO), "de outro chamado");

		getUrl(URL + "/listarPorChamado/" + chamado.getId())
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(2));
	}

	@Test
	public void listarPorChamadoInexistenteRetorna400() throws Exception {
		getUrl(URL + "/listarPorChamado/" + ID_INEXISTENTE)
				.andExpect(status().isBadRequest());
	}

	@Test
	public void deletarComoAdminRetorna200() throws Exception {
		Mensagem mensagem = criarMensagem(criarChamado(StatusChamado.ABERTO), "apagar");

		deleteUrl(URL + "/deletarPorId/" + mensagem.getId())
				.andExpect(status().isOk());

		assertFalse(mensagemRepository.existePorId(mensagem.getId(), EMPRESA_ID));
	}

	@Test
	public void deletarComoUsuarioComumRetorna403() throws Exception {
		Mensagem mensagem = criarMensagem(criarChamado(StatusChamado.ABERTO), "protegida");
		autenticarComoUsuarioComum();

		deleteUrl(URL + "/deletarPorId/" + mensagem.getId())
				.andExpect(status().isForbidden());
	}
}
