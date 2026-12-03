package br.com.vanguarderp.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;

import org.junit.jupiter.api.Test;

import br.com.vanguarderp.enums.StatusPedido;
import br.com.vanguarderp.model.ItemPedido;
import br.com.vanguarderp.model.Pedido;
import br.com.vanguarderp.model.Produto;

public class TestItemPedidoController extends BaseControllerTest {

	private static final String URL = "/api/itemPedido";

	private BigDecimal totalDoPedidoNoBanco(Long idPedido) {
		entityManager.clear();
		return pedidoRepository.buscarPorId(idPedido, EMPRESA_ID).orElseThrow().getTotal();
	}

	@Test
	public void cadastrarCalculaValoresEAtualizaTotalDoPedido() throws Exception {
		Pedido pedido = criarPedido(StatusPedido.PENDENTE);
		Produto produto = criarProduto("Produto Item " + sufixo(), 12.5, 100);

		postJson(URL + "/cadastrar", mapa("pedidoId", pedido.getId(), "produtoId", produto.getId(), "quantidade", 4, "desconto", 10))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.id").isNumber())
				.andExpect(jsonPath("$.produtoNome").value(produto.getNome()))
				.andExpect(jsonPath("$.precoUnitario").value(12.5))
				.andExpect(jsonPath("$.subTotal").value(50.0))
				.andExpect(jsonPath("$.desconto").value(10.0))
				.andExpect(jsonPath("$.total").value(40.0));

		assertEquals(0, new BigDecimal("40.00").compareTo(totalDoPedidoNoBanco(pedido.getId())));
	}

	@Test
	public void cadastrarMesmoProdutoDuasVezesRetorna400() throws Exception {
		Pedido pedido = criarPedido(StatusPedido.PENDENTE);
		Produto produto = criarProduto("Produto Repetido " + sufixo(), 10, 10);
		criarItem(pedido, produto, 1);

		postJson(URL + "/cadastrar", mapa("pedidoId", pedido.getId(), "produtoId", produto.getId(), "quantidade", 2))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Este produto já está no pedido. Altere a quantidade do item existente."));
	}

	@Test
	public void cadastrarQuantidadeZeroRetorna400() throws Exception {
		Pedido pedido = criarPedido(StatusPedido.PENDENTE);
		Produto produto = criarProduto("Produto Qtd " + sufixo(), 10, 10);

		postJson(URL + "/cadastrar", mapa("pedidoId", pedido.getId(), "produtoId", produto.getId(), "quantidade", 0))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("A quantidade deve ser maior que zero!"));
	}

	@Test
	public void cadastrarDescontoMaiorQueSubtotalRetorna400() throws Exception {
		Pedido pedido = criarPedido(StatusPedido.PENDENTE);
		Produto produto = criarProduto("Produto Desc " + sufixo(), 10, 10);

		postJson(URL + "/cadastrar", mapa("pedidoId", pedido.getId(), "produtoId", produto.getId(), "quantidade", 1, "desconto", 11))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("O desconto do item não pode ser maior que o subtotal do item."));
	}

	@Test
	public void cadastrarEmPedidoCanceladoRetorna400() throws Exception {
		Pedido pedido = criarPedido(StatusPedido.CANCELADO);
		Produto produto = criarProduto("Produto Canc " + sufixo(), 10, 10);

		postJson(URL + "/cadastrar", mapa("pedidoId", pedido.getId(), "produtoId", produto.getId(), "quantidade", 1))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Não é possível alterar itens de um pedido cancelado ou entregue."));
	}

	@Test
	public void cadastrarPedidoOuProdutoInexistenteRetorna400() throws Exception {
		Produto produto = criarProduto("Produto Orfao " + sufixo(), 10, 10);

		postJson(URL + "/cadastrar", mapa("pedidoId", ID_INEXISTENTE, "produtoId", produto.getId(), "quantidade", 1))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Pedido não encontrado para a empresa logada."));

		postJson(URL + "/cadastrar", mapa("pedidoId", criarPedido(StatusPedido.PENDENTE).getId(), "produtoId", ID_INEXISTENTE, "quantidade", 1))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Produto não encontrado para a empresa logada."));
	}

	@Test
	public void atualizarQuantidadeRecalculaPedido() throws Exception {
		Pedido pedido = criarPedido(StatusPedido.PENDENTE);
		Produto produto = criarProduto("Produto Atualizar " + sufixo(), 10, 10);
		ItemPedido item = criarItem(pedido, produto, 1);

		postJson(URL + "/atualizar", mapa("id", item.getId(), "pedidoId", pedido.getId(), "produtoId", produto.getId(), "quantidade", 3))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.quantidade").value(3.0))
				.andExpect(jsonPath("$.total").value(30.0));

		assertEquals(0, new BigDecimal("30.00").compareTo(totalDoPedidoNoBanco(pedido.getId())));
	}

	@Test
	public void atualizarComPedidoDiferenteRetorna400() throws Exception {
		Pedido pedido = criarPedido(StatusPedido.PENDENTE);
		Produto produto = criarProduto("Produto Outro Ped " + sufixo(), 10, 10);
		ItemPedido item = criarItem(pedido, produto, 1);
		Pedido outro = criarPedido(StatusPedido.PENDENTE);

		postJson(URL + "/atualizar", mapa("id", item.getId(), "pedidoId", outro.getId(), "produtoId", produto.getId(), "quantidade", 3))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("O item informado não pertence a este pedido."));
	}

	@Test
	public void listarPorPedidoEBuscarPorId() throws Exception {
		Pedido pedido = criarPedido(StatusPedido.PENDENTE);
		ItemPedido a = criarItem(pedido, criarProduto("Produto L1 " + sufixo(), 10, 10), 1);
		criarItem(pedido, criarProduto("Produto L2 " + sufixo(), 10, 10), 1);

		getUrl(URL + "/listarPorPedido/" + pedido.getId())
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(2));

		getUrl(URL + "/buscarPorId/" + a.getId())
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.pedidoId").value(pedido.getId()));
	}

	@Test
	public void listarPorPedidoInexistenteRetorna400() throws Exception {
		getUrl(URL + "/listarPorPedido/" + ID_INEXISTENTE)
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Pedido não encontrado para a empresa logada."));
	}

	/* Remover item faz parte de editar o pedido, então o usuário comum (vendedor) também pode */
	@Test
	public void deletarComoUsuarioComumRecalculaPedido() throws Exception {
		Pedido pedido = criarPedido(StatusPedido.PENDENTE);
		ItemPedido fica = criarItem(pedido, criarProduto("Produto Fica " + sufixo(), 10, 10), 2);
		ItemPedido sai = criarItem(pedido, criarProduto("Produto Sai " + sufixo(), 5, 10), 1);
		autenticarComoUsuarioComum();

		deleteUrl(URL + "/deletarPorId/" + sai.getId())
				.andExpect(status().isOk());

		assertEquals(0, fica.getTotal().compareTo(totalDoPedidoNoBanco(pedido.getId())));
	}

	@Test
	public void deletarItemDePedidoEntregueRetorna400() throws Exception {
		Pedido pedido = criarPedido(StatusPedido.ENTREGUE);
		ItemPedido item = criarItem(pedido, criarProduto("Produto Entregue " + sufixo(), 10, 10), 1);

		deleteUrl(URL + "/deletarPorId/" + item.getId())
				.andExpect(status().isBadRequest());
	}
}
