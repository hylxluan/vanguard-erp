package br.com.vanguarderp.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;

import org.junit.jupiter.api.Test;

import br.com.vanguarderp.enums.StatusPedido;
import br.com.vanguarderp.enums.TipoMovimentacaoProduto;
import br.com.vanguarderp.model.MovimentacaoProduto;
import br.com.vanguarderp.model.Pedido;
import br.com.vanguarderp.model.Produto;

public class TestPedidoController extends BaseControllerTest {

	private static final String URL = "/api/pedido";

	private Map<String, Object> pedidoValido() {
		return mapa("numeroPedido", "PED-" + sufixo(), "tipoPedido", "VENDA", "formaPagamento", "PIX",
				"clienteId", usuarioComum().getId(), "frete", 10, "taxas", 5);
	}

	/* ---------- cadastrar ---------- */

	@Test
	public void cadastrarAplicaDefaultsECalculaTotal() throws Exception {
		postJson(URL + "/cadastrar", pedidoValido())
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.id").isNumber())
				.andExpect(jsonPath("$.status").value("PENDENTE"))
				.andExpect(jsonPath("$.dataPedido").value(LocalDate.now().toString()))
				.andExpect(jsonPath("$.vendedorId").value(ADMIN_ID))
				.andExpect(jsonPath("$.clienteId").value(usuarioComum().getId()))
				.andExpect(jsonPath("$.clienteNome").value(usuarioComum().getClienteFuncionario().getPessoa().getNome()))
				.andExpect(jsonPath("$.subTotal").value(0.0))
				.andExpect(jsonPath("$.desconto").value(0.0))
				.andExpect(jsonPath("$.total").value(15.0));
	}

	@Test
	public void cadastrarNumeroDuplicadoRetorna400() throws Exception {
		Pedido existente = criarPedido(StatusPedido.PENDENTE);
		Map<String, Object> body = pedidoValido();
		body.put("numeroPedido", existente.getNumeroPedido().toLowerCase());

		postJson(URL + "/cadastrar", body)
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Já existe um pedido com este número."));
	}

	@Test
	public void cadastrarComoCanceladoRetorna400() throws Exception {
		Map<String, Object> body = pedidoValido();
		body.put("status", "CANCELADO");

		postJson(URL + "/cadastrar", body)
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Um pedido novo não pode ser cadastrado como cancelado ou entregue."));
	}

	@Test
	public void cadastrarClienteInexistenteRetorna400() throws Exception {
		Map<String, Object> body = pedidoValido();
		body.put("clienteId", ID_INEXISTENTE);

		postJson(URL + "/cadastrar", body)
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Cliente não encontrado para a empresa logada."));
	}

	@Test
	public void cadastrarSemClienteETipoRetorna400() throws Exception {
		postJson(URL + "/cadastrar", mapa("numeroPedido", "PED-" + sufixo(), "formaPagamento", "PIX"))
				.andExpect(status().isBadRequest());
	}

	@Test
	public void cadastrarDescontoMaiorQueTotalRetorna400() throws Exception {
		Map<String, Object> body = pedidoValido();
		body.put("desconto", 16);

		postJson(URL + "/cadastrar", body)
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("O desconto não pode ser maior que o valor do pedido (subtotal + frete + taxas)."));
	}

	@Test
	public void cadastrarFreteNegativoRetorna400() throws Exception {
		Map<String, Object> body = pedidoValido();
		body.put("frete", -1);

		postJson(URL + "/cadastrar", body)
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("O frete não pode ser negativo!"));
	}

	@Test
	public void cadastrarPagamentoAntesDoPedidoRetorna400() throws Exception {
		Map<String, Object> body = pedidoValido();
		body.put("dataPedido", "2026-01-10");
		body.put("dataPagamento", "2026-01-09");

		postJson(URL + "/cadastrar", body)
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("A data de pagamento não pode ser anterior à data do pedido."));
	}

	@Test
	public void cadastrarFormaPagamentoInvalidaRetorna400() throws Exception {
		Map<String, Object> body = pedidoValido();
		body.put("formaPagamento", "BITCOIN");

		postJson(URL + "/cadastrar", body)
				.andExpect(status().isBadRequest());
	}

	/* ---------- atualizar ---------- */

	@Test
	public void atualizarRecalculaComOsItensExistentes() throws Exception {
		Pedido pedido = criarPedido(StatusPedido.PENDENTE);
		Produto produto = criarProduto("Produto Pedido " + sufixo(), 20, 10);
		criarItem(pedido, produto, 3);

		Map<String, Object> body = pedidoValido();
		body.put("id", pedido.getId());
		body.put("numeroPedido", pedido.getNumeroPedido());
		body.put("desconto", 5);
		body.put("status", "CONFIRMADO");

		postJson(URL + "/atualizar", body)
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("CONFIRMADO"))
				.andExpect(jsonPath("$.subTotal").value(60.0))
				.andExpect(jsonPath("$.total").value(70.0));
	}

	@Test
	public void atualizarParaCanceladoRegistraDataCancelamento() throws Exception {
		Pedido pedido = criarPedido(StatusPedido.PENDENTE);
		Map<String, Object> body = pedidoValido();
		body.put("id", pedido.getId());
		body.put("numeroPedido", pedido.getNumeroPedido());
		body.put("status", "CANCELADO");

		postJson(URL + "/atualizar", body)
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("CANCELADO"))
				.andExpect(jsonPath("$.dataCancelamento").value(LocalDate.now().toString()));
	}

	@Test
	public void atualizarPedidoEntregueRetorna400() throws Exception {
		Pedido pedido = criarPedido(StatusPedido.ENTREGUE);
		Map<String, Object> body = pedidoValido();
		body.put("id", pedido.getId());
		body.put("numeroPedido", pedido.getNumeroPedido());

		postJson(URL + "/atualizar", body)
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Pedido cancelado ou entregue não pode ser alterado."));
	}

	@Test
	public void atualizarComNumeroDeOutroPedidoRetorna400() throws Exception {
		Pedido a = criarPedido(StatusPedido.PENDENTE);
		Pedido b = criarPedido(StatusPedido.PENDENTE);
		Map<String, Object> body = pedidoValido();
		body.put("id", b.getId());
		body.put("numeroPedido", a.getNumeroPedido());

		postJson(URL + "/atualizar", body)
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Já existe outro pedido com este número."));
	}

	/* ---------- consultas ---------- */

	@Test
	public void buscarPorNumeroEPorId() throws Exception {
		Pedido pedido = criarPedido(StatusPedido.PENDENTE);

		getUrl(URL + "/buscarPorNumero", "numeroPedido", pedido.getNumeroPedido().toLowerCase())
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(1))
				.andExpect(jsonPath("$[0].id").value(pedido.getId()));

		getUrl(URL + "/buscarPorId/" + pedido.getId())
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.numeroPedido").value(pedido.getNumeroPedido()));
	}

	@Test
	public void paginadoEListarETotal() throws Exception {
		long antes = pedidoRepository.total(EMPRESA_ID);
		Pedido pedido = criarPedido(StatusPedido.PENDENTE);

		getUrl(URL + "/paginado", "size", "1")
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[0].id").value(pedido.getId()));

		getUrl(URL + "/paginado", "sort", "total", "direction", "asc")
				.andExpect(status().isOk());

		getUrl(URL + "/listar")
				.andExpect(jsonPath("$[?(@.id == " + pedido.getId() + ")]").exists());

		getUrl(URL + "/total")
				.andExpect(jsonPath("$").value(antes + 1));
	}

	@Test
	public void paginadoSortInvalidoRetorna400() throws Exception {
		getUrl(URL + "/paginado", "sort", "cliente")
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Campo de ordenação inválido: cliente. Use: id, numeroPedido, dataPedido, status ou total."));
	}

	/* ---------- deletar ---------- */

	@Test
	public void deletarApagaOsItensJunto() throws Exception {
		Pedido pedido = criarPedido(StatusPedido.PENDENTE);
		criarItem(pedido, criarProduto("Produto Del " + sufixo(), 10, 10), 2);

		deleteUrl(URL + "/deletarPorId/" + pedido.getId())
				.andExpect(status().isOk());

		assertFalse(pedidoRepository.existePorId(pedido.getId(), EMPRESA_ID));
		assertEquals(0, itemPedidoRepository.findAllByPedido(pedido.getId(), EMPRESA_ID).size());
	}

	@Test
	public void deletarPedidoEntregueRetorna400() throws Exception {
		Pedido pedido = criarPedido(StatusPedido.ENTREGUE);

		deleteUrl(URL + "/deletarPorId/" + pedido.getId())
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Pedido entregue não pode ser deletado."));
	}

	@Test
	public void deletarPedidoComMovimentacaoRetorna400() throws Exception {
		Pedido pedido = criarPedido(StatusPedido.PENDENTE);
		MovimentacaoProduto mov = new MovimentacaoProduto();
		mov.setProduto(criarProduto("Produto Mov Ped " + sufixo(), 10, 10));
		mov.setPedido(pedido);
		mov.setTipoMovimentacaoProduto(TipoMovimentacaoProduto.SAIDA_VENDA);
		mov.setQuantidade(1.0);
		mov.setValorPreco(BigDecimal.TEN);
		mov.setDataMovimento(LocalDate.now());
		mov.setEmpresa(empresa());
		movimentacaoProdutoRepository.saveAndFlush(mov);

		deleteUrl(URL + "/deletarPorId/" + pedido.getId())
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Este pedido possui movimentações de estoque vinculadas e não pode ser deletado."));
	}

	@Test
	public void deletarComoUsuarioComumRetorna403() throws Exception {
		Pedido pedido = criarPedido(StatusPedido.PENDENTE);
		autenticarComoUsuarioComum();

		deleteUrl(URL + "/deletarPorId/" + pedido.getId())
				.andExpect(status().isForbidden());
	}

	/* Usuário comum (vendedor) consegue lançar pedido: só as exclusões são de administrador */
	@Test
	public void usuarioComumCadastraPedidoComoVendedor() throws Exception {
		autenticarComoUsuarioComum();

		postJson(URL + "/cadastrar", pedidoValido())
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.vendedorId").value(usuarioComum().getId()));
	}
}
