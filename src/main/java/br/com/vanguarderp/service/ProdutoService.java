package br.com.vanguarderp.service;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.vanguarderp.dto.ProdutoDTO;
import br.com.vanguarderp.exceptions.MsgApiException;
import br.com.vanguarderp.model.Categoria;
import br.com.vanguarderp.model.Produto;
import br.com.vanguarderp.repository.CategoriaRepository;
import br.com.vanguarderp.repository.ItemPedidoRepository;
import br.com.vanguarderp.repository.MovimentacaoProdutoRepository;
import br.com.vanguarderp.repository.ProdutoRepository;
import br.com.vanguarderp.util.PaginacaoUtil;
import br.com.vanguarderp.util.TextoUtil;

@Service
@Transactional(readOnly = true)
public class ProdutoService {

	private static final Map<String, String> CAMPOS_ORDENACAO = Map.of(
			"id", "id",
			"nome", "nome",
			"preco", "preco",
			"estoque", "estoque",
			"categoria", "categoria.nome");

	private static final String CAMPOS_PERMITIDOS = "id, nome, preco, estoque ou categoria";

	@Autowired
	private ProdutoRepository produtoRepository;

	@Autowired
	private CategoriaRepository categoriaRepository;

	@Autowired
	private ItemPedidoRepository itemPedidoRepository;

	@Autowired
	private MovimentacaoProdutoRepository movimentacaoProdutoRepository;

	@Autowired
	private UsuarioLogadoService usuarioLogadoService;

	@Transactional
	public ProdutoDTO salvarProduto(ProdutoDTO dto) {
		Long idEmpresa = usuarioLogadoService.getIdEmpresaLogada();

		if (produtoRepository.existePorNome(dto.getNome(), idEmpresa)) {
			throw new MsgApiException("Já existe um produto com o mesmo nome para a empresa logada.");
		}

		Produto produto = new Produto();
		produto.setEmpresa(usuarioLogadoService.getEmpresaLogada());
		preencherEValidar(produto, dto, null, idEmpresa);

		return converterParaDto(produtoRepository.saveAndFlush(produto));
	}

	@Transactional
	public ProdutoDTO atualizarProduto(ProdutoDTO dto) {
		if (dto.getId() == null) {
			throw new MsgApiException("Informe o id do produto que será atualizado.");
		}

		Long idEmpresa = usuarioLogadoService.getIdEmpresaLogada();

		Produto produto = produtoRepository.buscarPorId(dto.getId(), idEmpresa)
				.orElseThrow(() -> new MsgApiException("Produto não encontrado para a empresa logada."));

		if (produtoRepository.existePorNomeDiferenteId(dto.getId(), dto.getNome(), idEmpresa)) {
			throw new MsgApiException("Já existe outro produto com este mesmo nome, informe outro nome.");
		}

		preencherEValidar(produto, dto, produto.getId(), idEmpresa);

		return converterParaDto(produtoRepository.saveAndFlush(produto));
	}

	private void preencherEValidar(Produto produto, ProdutoDTO dto, Long idAtual, Long idEmpresa) {
		String sku = TextoUtil.textoOuNull(dto.getSku());
		String codigoBarra = TextoUtil.trim(dto.getCodigoBarra());

		if (sku != null && produtoRepository.existePorSku(sku, idAtual)) {
			throw new MsgApiException("Já existe um produto cadastrado com este SKU.");
		}

		if (produtoRepository.existePorCodigoBarra(codigoBarra, idAtual, idEmpresa)) {
			throw new MsgApiException("Já existe um produto com este código de barra para a empresa logada.");
		}

		Categoria categoria = categoriaRepository.buscarPorId(dto.getCategoriaId(), idEmpresa)
				.orElseThrow(() -> new MsgApiException("Categoria não encontrada para a empresa logada."));

		produto.setNome(TextoUtil.trim(dto.getNome()));
		produto.setDescricao(TextoUtil.textoOuNull(dto.getDescricao()));
		produto.setImagem(dto.getImagem());
		produto.setUnidadeMedida(dto.getUnidadeMedida());
		produto.setPreco(dto.getPreco());
		produto.setEstoque(dto.getEstoque());
		produto.setEstoqueMin(dto.getEstoqueMin());
		produto.setSku(sku);
		produto.setCodigoBarra(codigoBarra);
		produto.setCategoria(categoria);
	}

	@Transactional
	public void deleteProdutoByIdAndEmpresa(Long id, Long idEmpresa) {
		if (!produtoRepository.existePorId(id, idEmpresa)) {
			throw new MsgApiException("Produto não encontrado para a empresa logada, portanto não pode ser deletado.");
		}

		if (itemPedidoRepository.existePorProduto(id, idEmpresa)) {
			throw new MsgApiException("Este produto está em itens de pedido e não pode ser deletado.");
		}

		if (movimentacaoProdutoRepository.existePorProduto(id, idEmpresa)) {
			throw new MsgApiException("Este produto possui movimentações de estoque e não pode ser deletado.");
		}

		produtoRepository.deleteById(id, idEmpresa);
	}

	public List<ProdutoDTO> listarProdutosDto(Long empresaId) {
		return converterListaParaDto(produtoRepository.listar(empresaId));
	}

	public List<ProdutoDTO> listarProdutosPaginadoDto(Long empresaId, int page, int size, String sort, String direction) {
		Pageable pageable = PaginacaoUtil.criarPageable(page, size, sort, direction, CAMPOS_ORDENACAO, CAMPOS_PERMITIDOS);
		return converterListaParaDto(produtoRepository.listarPaginado(empresaId, pageable).getContent());
	}

	public ProdutoDTO buscarProdutoDtoPorId(Long id, Long empresaId) {
		return converterParaDto(produtoRepository.buscarPorId(id, empresaId)
				.orElseThrow(() -> new MsgApiException("Produto não encontrado para a empresa logada.")));
	}

	public List<ProdutoDTO> buscarProdutosDtoPorNome(String nome, Long idEmpresa) {
		return converterListaParaDto(produtoRepository.buscaPorNome(nome, idEmpresa));
	}

	public List<Produto> getAllProdutos(Long idEmpresa) {
		return produtoRepository.findAll(idEmpresa);
	}

	public List<Produto> getBuscaPorNome(String nome, Long idEmpresa) {
		return produtoRepository.buscaPorNome(nome, idEmpresa);
	}

	public boolean existeProdutoPorNome(String nome, Long idEmpresa) {
		return produtoRepository.existePorNome(nome, idEmpresa);
	}

	public boolean existeProdutoPorNomeDiferenteId(Long id, String nome, Long idEmpresa) {
		return produtoRepository.existePorNomeDiferenteId(id, nome, idEmpresa);
	}

	public Page<Produto> listarProdutosPaginado(Long empresaId, Pageable pageable) {
		return produtoRepository.listarPaginado(empresaId, pageable);
	}

	public long totalProdutos(Long empresaId) {
		return produtoRepository.total(empresaId);
	}

	public Optional<Produto> buscarProdutoPorId(Long id, Long empresaId) {
		return produtoRepository.buscarPorId(id, empresaId);
	}

	public List<Produto> buscarProdutosPorIds(Iterable<Long> ids, Long empresaId) {
		return produtoRepository.buscarPorIds(ids, empresaId);
	}

	public boolean existeProdutoPorId(Long id, Long empresaId) {
		return produtoRepository.existePorId(id, empresaId);
	}

	public List<Produto> listarProdutos(Long empresaId) {
		return produtoRepository.listar(empresaId);
	}

	@Transactional
	public long deletarProdutosPorIds(Iterable<Long> ids, Long empresaId) {
		return produtoRepository.deletarAllPorIds(ids, empresaId);
	}

	@Transactional
	public long deletarTodosProdutos(Long empresaId) {
		return produtoRepository.deletarAll(empresaId);
	}

	private ProdutoDTO converterParaDto(Produto produto) {
		ProdutoDTO dto = new ProdutoDTO();
		dto.setId(produto.getId());
		dto.setNome(produto.getNome());
		dto.setDescricao(produto.getDescricao());
		dto.setImagem(produto.getImagem());
		dto.setUnidadeMedida(produto.getUnidadeMedida());
		dto.setPreco(produto.getPreco());
		dto.setEstoque(produto.getEstoque());
		dto.setEstoqueMin(produto.getEstoqueMin());
		dto.setSku(produto.getSku());
		dto.setCodigoBarra(produto.getCodigoBarra());
		dto.setCategoriaId(produto.getCategoria().getId());
		dto.setCategoriaNome(produto.getCategoria().getNome());
		dto.setEmpresaId(produto.getEmpresa().getId());
		return dto;
	}

	private List<ProdutoDTO> converterListaParaDto(List<Produto> produtos) {
		return produtos.stream().map(this::converterParaDto).toList();
	}

}
