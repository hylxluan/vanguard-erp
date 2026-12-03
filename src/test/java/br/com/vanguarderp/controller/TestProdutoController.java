package br.com.vanguarderp.controller;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;

import org.junit.jupiter.api.Test;

import br.com.vanguarderp.enums.StatusPedido;
import br.com.vanguarderp.enums.TipoMovimentacaoProduto;
import br.com.vanguarderp.model.Categoria;
import br.com.vanguarderp.model.MovimentacaoProduto;
import br.com.vanguarderp.model.Produto;

public class TestProdutoController extends BaseControllerTest {

	private static final String URL = "/api/produto";

	private Map<String, Object> produtoValido(Categoria categoria) {
		String s = sufixo();
		return mapa("nome", "Produto Novo " + s, "descricao", "Produto de teste", "imagem", "img.png",
				"unidadeMedida", "UNIDADE", "preco", 25.5, "estoque", 10, "estoqueMin", 2,
				"sku", "SKU-" + s, "codigoBarra", "789" + s, "categoriaId", categoria.getId());
	}

	/* ---------- cadastrar ---------- */

	@Test
	public void cadastrarRetorna200ComNomeDaCategoria() throws Exception {
		Categoria categoria = criarCategoria("Cat Produto " + sufixo());
		Map<String, Object> body = produtoValido(categoria);

		postJson(URL + "/cadastrar", body)
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.id").isNumber())
				.andExpect(jsonPath("$.nome").value(body.get("nome")))
				.andExpect(jsonPath("$.preco").value(25.5))
				.andExpect(jsonPath("$.categoriaId").value(categoria.getId()))
				.andExpect(jsonPath("$.categoriaNome").value(categoria.getNome()))
				.andExpect(jsonPath("$.empresaId").value(EMPRESA_ID));
	}

	@Test
	public void cadastrarNomeDuplicadoIgnorandoCaixaRetorna400() throws Exception {
		Produto existente = criarProduto("Produto Dup " + sufixo(), 10, 1);
		Map<String, Object> body = produtoValido(existente.getCategoria());
		body.put("nome", existente.getNome().toLowerCase());

		postJson(URL + "/cadastrar", body)
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Já existe um produto com o mesmo nome para a empresa logada."));
	}

	@Test
	public void cadastrarSkuDuplicadoRetorna400() throws Exception {
		Categoria categoria = criarCategoria("Cat Sku " + sufixo());
		Map<String, Object> primeiro = produtoValido(categoria);
		postJson(URL + "/cadastrar", primeiro).andExpect(status().isOk());

		Map<String, Object> segundo = produtoValido(categoria);
		segundo.put("sku", primeiro.get("sku"));

		postJson(URL + "/cadastrar", segundo)
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Já existe um produto cadastrado com este SKU."));
	}

	@Test
	public void cadastrarCodigoBarraDuplicadoRetorna400() throws Exception {
		Produto existente = criarProduto("Produto CB " + sufixo(), 10, 1);
		Map<String, Object> body = produtoValido(existente.getCategoria());
		body.put("codigoBarra", existente.getCodigoBarra());

		postJson(URL + "/cadastrar", body)
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Já existe um produto com este código de barra para a empresa logada."));
	}

	@Test
	public void cadastrarCategoriaInexistenteRetorna400() throws Exception {
		Map<String, Object> body = produtoValido(criarCategoria("Cat X " + sufixo()));
		body.put("categoriaId", ID_INEXISTENTE);

		postJson(URL + "/cadastrar", body)
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Categoria não encontrada para a empresa logada."));
	}

	@Test
	public void cadastrarPrecoNegativoRetorna400() throws Exception {
		Map<String, Object> body = produtoValido(criarCategoria("Cat Preco " + sufixo()));
		body.put("preco", -1);

		postJson(URL + "/cadastrar", body)
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Preço do produto não pode ser negativo!"));
	}

	@Test
	public void cadastrarEstoqueMinimoZeroRetorna400() throws Exception {
		Map<String, Object> body = produtoValido(criarCategoria("Cat Min " + sufixo()));
		body.put("estoqueMin", 0);

		postJson(URL + "/cadastrar", body)
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Estoque mínimo deve ser de pelo menos 1!"));
	}

	@Test
	public void cadastrarUnidadeMedidaInvalidaRetorna400() throws Exception {
		Map<String, Object> body = produtoValido(criarCategoria("Cat Un " + sufixo()));
		body.put("unidadeMedida", "LITRO");

		postJson(URL + "/cadastrar", body)
				.andExpect(status().isBadRequest());
	}

	/* ---------- atualizar ---------- */

	@Test
	public void atualizarRetorna200() throws Exception {
		Produto produto = criarProduto("Produto Antigo " + sufixo(), 10, 5);
		Categoria outraCategoria = criarCategoria("Cat Nova " + sufixo());
		Map<String, Object> body = produtoValido(outraCategoria);
		body.put("id", produto.getId());
		body.put("preco", 99.9);

		postJson(URL + "/atualizar", body)
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.id").value(produto.getId()))
				.andExpect(jsonPath("$.preco").value(99.9))
				.andExpect(jsonPath("$.categoriaNome").value(outraCategoria.getNome()));
	}

	@Test
	public void atualizarMantendoProprioCodigoBarraRetorna200() throws Exception {
		Produto produto = criarProduto("Produto Mesmo CB " + sufixo(), 10, 5);
		Map<String, Object> body = produtoValido(produto.getCategoria());
		body.put("id", produto.getId());
		body.put("nome", produto.getNome());
		body.put("codigoBarra", produto.getCodigoBarra());

		postJson(URL + "/atualizar", body)
				.andExpect(status().isOk());
	}

	@Test
	public void atualizarParaNomeDeOutroProdutoRetorna400() throws Exception {
		Produto a = criarProduto("Produto A " + sufixo(), 10, 5);
		Produto b = criarProduto("Produto B " + sufixo(), 10, 5);
		Map<String, Object> body = produtoValido(b.getCategoria());
		body.put("id", b.getId());
		body.put("nome", a.getNome());

		postJson(URL + "/atualizar", body)
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Já existe outro produto com este mesmo nome, informe outro nome."));
	}

	@Test
	public void atualizarIdInexistenteRetorna400() throws Exception {
		Map<String, Object> body = produtoValido(criarCategoria("Cat Inex " + sufixo()));
		body.put("id", ID_INEXISTENTE);

		postJson(URL + "/atualizar", body)
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Produto não encontrado para a empresa logada."));
	}

	/* ---------- consultas ---------- */

	@Test
	public void paginadoOrdenaPorPrecoDesc() throws Exception {
		Produto caro = criarProduto("Produto Caro " + sufixo(), 99999999, 1);

		getUrl(URL + "/paginado", "sort", "preco", "direction", "desc", "size", "1")
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[0].id").value(caro.getId()));
	}

	@Test
	public void buscarPorNomeIgnoraAcento() throws Exception {
		String s = sufixo();
		Produto produto = criarProduto("Café Torrado " + s, 30, 10);

		getUrl(URL + "/buscarPorNome", "nome", "cafe torrado " + s)
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(1))
				.andExpect(jsonPath("$[0].id").value(produto.getId()));
	}

	@Test
	public void buscarPorIdListarETotal() throws Exception {
		long antes = produtoRepository.total(EMPRESA_ID);
		Produto produto = criarProduto("Produto Consulta " + sufixo(), 10, 5);

		getUrl(URL + "/buscarPorId/" + produto.getId())
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.nome").value(produto.getNome()));

		getUrl(URL + "/listar")
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[?(@.id == " + produto.getId() + ")]").exists());

		getUrl(URL + "/total")
				.andExpect(jsonPath("$").value(antes + 1));
	}

	@Test
	public void buscarPorIdInexistenteRetorna400() throws Exception {
		getUrl(URL + "/buscarPorId/" + ID_INEXISTENTE)
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Produto não encontrado para a empresa logada."));
	}

	/* ---------- deletar ---------- */

	@Test
	public void deletarComoAdminRetorna200() throws Exception {
		Produto produto = criarProduto("Produto Deletar " + sufixo(), 10, 5);

		deleteUrl(URL + "/deletarPorId/" + produto.getId())
				.andExpect(status().isOk());

		assertFalse(produtoRepository.existePorId(produto.getId(), EMPRESA_ID));
	}

	@Test
	public void deletarComoUsuarioComumRetorna403() throws Exception {
		Produto produto = criarProduto("Produto Protegido " + sufixo(), 10, 5);
		autenticarComoUsuarioComum();

		deleteUrl(URL + "/deletarPorId/" + produto.getId())
				.andExpect(status().isForbidden());

		assertTrue(produtoRepository.existePorId(produto.getId(), EMPRESA_ID));
	}

	@Test
	public void deletarProdutoEmItemDePedidoRetorna400() throws Exception {
		Produto produto = criarProduto("Produto Vendido " + sufixo(), 10, 5);
		criarItem(criarPedido(StatusPedido.PENDENTE), produto, 1);

		deleteUrl(URL + "/deletarPorId/" + produto.getId())
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Este produto está em itens de pedido e não pode ser deletado."));
	}

	@Test
	public void deletarProdutoComMovimentacaoRetorna400() throws Exception {
		Produto produto = criarProduto("Produto Movimentado " + sufixo(), 10, 5);
		MovimentacaoProduto mov = new MovimentacaoProduto();
		mov.setProduto(produto);
		mov.setTipoMovimentacaoProduto(TipoMovimentacaoProduto.ENTRADA_COMPRA);
		mov.setQuantidade(1.0);
		mov.setValorPreco(BigDecimal.TEN);
		mov.setDataMovimento(LocalDate.now());
		mov.setEmpresa(empresa());
		movimentacaoProdutoRepository.saveAndFlush(mov);

		deleteUrl(URL + "/deletarPorId/" + produto.getId())
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Este produto possui movimentações de estoque e não pode ser deletado."));
	}

	/* Regra nova no CategoriaService: categoria em uso não pode ser apagada */
	@Test
	public void deletarCategoriaComProdutoRetorna400() throws Exception {
		Produto produto = criarProduto("Produto Da Categoria " + sufixo(), 10, 5);

		deleteUrl("/api/categoria/deletarPorId/" + produto.getCategoria().getId())
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Esta categoria possui produtos vinculados e não pode ser deletada."));
	}
}
