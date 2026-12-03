package br.com.vanguarderp.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;

import br.com.vanguarderp.enums.StatusPedido;
import br.com.vanguarderp.model.Pedido;
import br.com.vanguarderp.model.Produto;

public class TestMovimentacaoProdutoController extends BaseControllerTest {

	private static final String URL = "/api/movimentacaoProduto";

	private double estoqueNoBanco(Long idProduto) {
		entityManager.flush();
		entityManager.clear();
		return produtoRepository.buscarPorId(idProduto, EMPRESA_ID).orElseThrow().getEstoque();
	}

	private Long movimentar(Produto produto, String tipo, double quantidade) throws Exception {
		return idDaResposta(postJson(URL + "/cadastrar", mapa("produtoId", produto.getId(), "tipoMovimentacaoProduto", tipo, "quantidade", quantidade))
				.andExpect(status().isOk()));
	}

	@Test
	public void entradaSomaNoEstoqueEUsaPrecoDoProduto() throws Exception {
		Produto produto = criarProduto("Produto Entrada " + sufixo(), 7.5, 10);

		postJson(URL + "/cadastrar", mapa("produtoId", produto.getId(), "tipoMovimentacaoProduto", "ENTRADA_COMPRA", "quantidade", 5))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.valorPreco").value(7.5))
				.andExpect(jsonPath("$.dataMovimento").value(LocalDate.now().toString()))
				.andExpect(jsonPath("$.estoqueAtualProduto").value(15.0));

		assertEquals(15.0, estoqueNoBanco(produto.getId()));
	}

	@Test
	public void saidaSubtraiDoEstoque() throws Exception {
		Produto produto = criarProduto("Produto Saida " + sufixo(), 10, 10);

		movimentar(produto, "SAIDA_VENDA", 4);

		assertEquals(6.0, estoqueNoBanco(produto.getId()));
	}

	@Test
	public void saidaMaiorQueEstoqueRetorna400ENaoAlteraEstoque() throws Exception {
		Produto produto = criarProduto("Produto Sem Saldo " + sufixo(), 10, 3);

		postJson(URL + "/cadastrar", mapa("produtoId", produto.getId(), "tipoMovimentacaoProduto", "SAIDA_VENDA", "quantidade", 5))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Estoque insuficiente para o produto " + produto.getNome() + ". Disponível: 3.0, solicitado: 5.0."));

		assertEquals(3.0, estoqueNoBanco(produto.getId()));
	}

	@Test
	public void reservaNaoAlteraEstoque() throws Exception {
		Produto produto = criarProduto("Produto Reserva " + sufixo(), 10, 10);

		movimentar(produto, "RESERVA_ESTOQUE", 4);

		assertEquals(10.0, estoqueNoBanco(produto.getId()));
	}

	@Test
	public void cadastrarComPedidoEListarPorPedido() throws Exception {
		Produto produto = criarProduto("Produto Mov Pedido " + sufixo(), 10, 10);
		Pedido pedido = criarPedido(StatusPedido.CONFIRMADO);

		postJson(URL + "/cadastrar", mapa("produtoId", produto.getId(), "pedidoId", pedido.getId(),
				"tipoMovimentacaoProduto", "SAIDA_VENDA", "quantidade", 1))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.pedidoId").value(pedido.getId()));

		getUrl(URL + "/listarPorPedido/" + pedido.getId())
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(1));
	}

	@Test
	public void cadastrarValidacoesRetornam400() throws Exception {
		Produto produto = criarProduto("Produto Validacao " + sufixo(), 10, 10);

		postJson(URL + "/cadastrar", mapa("produtoId", produto.getId(), "tipoMovimentacaoProduto", "ENTRADA_COMPRA", "quantidade", 0))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("A quantidade deve ser maior que zero!"));

		postJson(URL + "/cadastrar", mapa("produtoId", produto.getId(), "quantidade", 1))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("O tipo de movimentação deve ser informado!"));

		postJson(URL + "/cadastrar", mapa("produtoId", ID_INEXISTENTE, "tipoMovimentacaoProduto", "ENTRADA_COMPRA", "quantidade", 1))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Produto não encontrado para a empresa logada."));

		postJson(URL + "/cadastrar", mapa("produtoId", produto.getId(), "pedidoId", ID_INEXISTENTE, "tipoMovimentacaoProduto", "ENTRADA_COMPRA", "quantidade", 1))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Pedido não encontrado para a empresa logada."));
	}

	@Test
	public void atualizarEstornaAnteriorEAplicaNova() throws Exception {
		Produto produto = criarProduto("Produto Atualiza Mov " + sufixo(), 10, 10);
		Long idMov = movimentar(produto, "ENTRADA_COMPRA", 5);

		postJson(URL + "/atualizar", mapa("id", idMov, "produtoId", produto.getId(), "tipoMovimentacaoProduto", "SAIDA_PERDA", "quantidade", 2))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.tipoMovimentacaoProduto").value("SAIDA_PERDA"));

		/* 10 + 5 (entrada) - 5 (estorno) - 2 (nova saída) */
		assertEquals(8.0, estoqueNoBanco(produto.getId()));
	}

	@Test
	public void atualizarTrocandoDeProdutoMoveOSaldo() throws Exception {
		Produto a = criarProduto("Produto Mov A " + sufixo(), 10, 10);
		Produto b = criarProduto("Produto Mov B " + sufixo(), 10, 10);
		Long idMov = movimentar(a, "ENTRADA_COMPRA", 5);

		postJson(URL + "/atualizar", mapa("id", idMov, "produtoId", b.getId(), "tipoMovimentacaoProduto", "ENTRADA_COMPRA", "quantidade", 5))
				.andExpect(status().isOk());

		assertEquals(10.0, estoqueNoBanco(a.getId()));
		assertEquals(15.0, estoqueNoBanco(b.getId()));
	}

	@Test
	public void deletarEstornaOEstoque() throws Exception {
		Produto produto = criarProduto("Produto Del Mov " + sufixo(), 10, 10);
		Long idMov = movimentar(produto, "SAIDA_VENDA", 4);

		deleteUrl(URL + "/deletarPorId/" + idMov)
				.andExpect(status().isOk());

		assertEquals(10.0, estoqueNoBanco(produto.getId()));
		assertFalse(movimentacaoProdutoRepository.existePorId(idMov, EMPRESA_ID));
	}

	@Test
	public void deletarEntradaJaConsumidaRetorna400() throws Exception {
		Produto produto = criarProduto("Produto Consumido " + sufixo(), 10, 0);
		Long idEntrada = movimentar(produto, "ENTRADA_COMPRA", 5);
		movimentar(produto, "SAIDA_VENDA", 4);

		deleteUrl(URL + "/deletarPorId/" + idEntrada)
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Não é possível estornar esta entrada: o produto " + produto.getNome() + " já não tem estoque suficiente (1.0)."));
	}

	@Test
	public void deletarComoUsuarioComumRetorna403() throws Exception {
		Produto produto = criarProduto("Produto Mov 403 " + sufixo(), 10, 10);
		Long idMov = movimentar(produto, "ENTRADA_COMPRA", 1);
		autenticarComoUsuarioComum();

		deleteUrl(URL + "/deletarPorId/" + idMov)
				.andExpect(status().isForbidden());
	}

	@Test
	public void consultasPorIdProdutoPaginadoETotal() throws Exception {
		long antes = movimentacaoProdutoRepository.total(EMPRESA_ID);
		Produto produto = criarProduto("Produto Consulta Mov " + sufixo(), 10, 10);
		Long idMov = movimentar(produto, "ENTRADA_AJUSTE", 1);

		getUrl(URL + "/buscarPorId/" + idMov)
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.produtoId").value(produto.getId()));

		getUrl(URL + "/listarPorProduto/" + produto.getId())
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(1));

		getUrl(URL + "/listar")
				.andExpect(jsonPath("$[?(@.id == " + idMov + ")]").exists());

		getUrl(URL + "/paginado", "sort", "produto", "direction", "asc")
				.andExpect(status().isOk());

		getUrl(URL + "/total")
				.andExpect(jsonPath("$").value(antes + 1));
	}

	@Test
	public void listarPorProdutoInexistenteRetorna400() throws Exception {
		getUrl(URL + "/listarPorProduto/" + ID_INEXISTENTE)
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Produto não encontrado para a empresa logada."));
	}
}
