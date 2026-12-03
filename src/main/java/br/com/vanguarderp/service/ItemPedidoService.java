package br.com.vanguarderp.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.vanguarderp.dto.ItemPedidoDTO;
import br.com.vanguarderp.exceptions.MsgApiException;
import br.com.vanguarderp.model.ItemPedido;
import br.com.vanguarderp.model.Pedido;
import br.com.vanguarderp.model.Produto;
import br.com.vanguarderp.repository.ItemPedidoRepository;
import br.com.vanguarderp.repository.PedidoRepository;
import br.com.vanguarderp.repository.ProdutoRepository;

@Service
@Transactional(readOnly = true)
public class ItemPedidoService {

	@Autowired
	private ItemPedidoRepository itemPedidoRepository;

	@Autowired
	private PedidoRepository pedidoRepository;

	@Autowired
	private ProdutoRepository produtoRepository;

	@Autowired
	private PedidoService pedidoService;

	@Autowired
	private UsuarioLogadoService usuarioLogadoService;

	@Transactional
	public ItemPedidoDTO salvarItemPedido(ItemPedidoDTO dto) {
		Long idEmpresa = usuarioLogadoService.getIdEmpresaLogada();

		Pedido pedido = buscarPedidoEditavel(dto.getPedidoId(), idEmpresa);
		Produto produto = buscarProduto(dto.getProdutoId(), idEmpresa);

		if (itemPedidoRepository.existePorProdutoNoPedido(produto.getId(), pedido.getId(), null, idEmpresa)) {
			throw new MsgApiException("Este produto já está no pedido. Altere a quantidade do item existente.");
		}

		ItemPedido item = new ItemPedido();
		item.setEmpresa(usuarioLogadoService.getEmpresaLogada());
		item.setPedido(pedido);
		preencherECalcular(item, produto, dto);

		item = itemPedidoRepository.saveAndFlush(item);
		pedidoService.recalcularTotais(pedido.getId(), idEmpresa);

		return converterParaDto(item);
	}

	@Transactional
	public ItemPedidoDTO atualizarItemPedido(ItemPedidoDTO dto) {
		if (dto.getId() == null) {
			throw new MsgApiException("Informe o id do item de pedido que será atualizado.");
		}

		Long idEmpresa = usuarioLogadoService.getIdEmpresaLogada();

		ItemPedido item = itemPedidoRepository.buscarPorId(dto.getId(), idEmpresa)
				.orElseThrow(() -> new MsgApiException("Item de pedido não encontrado para a empresa logada."));

		if (!item.getPedido().getId().equals(dto.getPedidoId())) {
			throw new MsgApiException("O item informado não pertence a este pedido.");
		}

		validarPedidoEditavel(item.getPedido());
		Produto produto = buscarProduto(dto.getProdutoId(), idEmpresa);

		if (itemPedidoRepository.existePorProdutoNoPedido(produto.getId(), item.getPedido().getId(), item.getId(), idEmpresa)) {
			throw new MsgApiException("Este produto já está em outro item do pedido.");
		}

		preencherECalcular(item, produto, dto);

		item = itemPedidoRepository.saveAndFlush(item);
		pedidoService.recalcularTotais(item.getPedido().getId(), idEmpresa);

		return converterParaDto(item);
	}

	@Transactional
	public void deletarItemPedido(Long id, Long idEmpresa) {
		ItemPedido item = itemPedidoRepository.buscarPorId(id, idEmpresa)
				.orElseThrow(() -> new MsgApiException("Item de pedido não encontrado para a empresa logada, portanto não pode ser deletado."));

		validarPedidoEditavel(item.getPedido());
		Long idPedido = item.getPedido().getId();

		itemPedidoRepository.deleteByIdAndPedido(id, idPedido, idEmpresa);
		pedidoService.recalcularTotais(idPedido, idEmpresa);
	}

	public List<ItemPedidoDTO> listarItensDoPedidoDto(Long idPedido, Long idEmpresa) {
		if (!pedidoRepository.existePorId(idPedido, idEmpresa)) {
			throw new MsgApiException("Pedido não encontrado para a empresa logada.");
		}
		return converterListaParaDto(itemPedidoRepository.findAllByPedido(idPedido, idEmpresa));
	}

	public ItemPedidoDTO buscarItemPedidoDtoPorId(Long id, Long idEmpresa) {
		return converterParaDto(itemPedidoRepository.buscarPorId(id, idEmpresa)
				.orElseThrow(() -> new MsgApiException("Item de pedido não encontrado para a empresa logada.")));
	}

	private void preencherECalcular(ItemPedido item, Produto produto, ItemPedidoDTO dto) {
		BigDecimal precoUnitario = BigDecimal.valueOf(produto.getPreco());
		BigDecimal subTotal = precoUnitario.multiply(BigDecimal.valueOf(dto.getQuantidade())).setScale(2, RoundingMode.HALF_UP);
		BigDecimal desconto = (dto.getDesconto() == null ? BigDecimal.ZERO : dto.getDesconto()).setScale(2, RoundingMode.HALF_UP);

		if (desconto.compareTo(subTotal) > 0) {
			throw new MsgApiException("O desconto do item não pode ser maior que o subtotal do item.");
		}

		item.setProduto(produto);
		item.setQuantidade(dto.getQuantidade());
		item.setSubTotal(subTotal);
		item.setDesconto(desconto);
		item.setTotal(subTotal.subtract(desconto));
	}

	private Pedido buscarPedidoEditavel(Long idPedido, Long idEmpresa) {
		Pedido pedido = pedidoRepository.buscarPorId(idPedido, idEmpresa)
				.orElseThrow(() -> new MsgApiException("Pedido não encontrado para a empresa logada."));
		validarPedidoEditavel(pedido);
		return pedido;
	}

	private void validarPedidoEditavel(Pedido pedido) {
		if (PedidoService.STATUS_ENCERRADOS.contains(pedido.getStatus())) {
			throw new MsgApiException("Não é possível alterar itens de um pedido cancelado ou entregue.");
		}
	}

	private Produto buscarProduto(Long idProduto, Long idEmpresa) {
		return produtoRepository.buscarPorId(idProduto, idEmpresa)
				.orElseThrow(() -> new MsgApiException("Produto não encontrado para a empresa logada."));
	}

	public List<ItemPedido> getAllItensPedido(Long idPedido, Long idEmpresa) {
		return itemPedidoRepository.findAll(idPedido, idEmpresa);
	}

	public List<ItemPedido> getBuscaPorNome(String nome, Long idPedido, Long idEmpresa) {
		return itemPedidoRepository.buscaPorNome(nome, idPedido, idEmpresa);
	}

	public boolean existeItemPedidoPorNome(String nome, Long idPedido, Long idEmpresa) {
		return itemPedidoRepository.existePorNome(nome, idPedido, idEmpresa);
	}

	public boolean existeItemPedidoPorNomeDiferenteId(Long id, String nome, Long idPedido, Long idEmpresa) {
		return itemPedidoRepository.existePorNomeDiferenteId(id, nome, idPedido, idEmpresa);
	}

	@Transactional
	public void deleteItemPedidoByIdAndPedido(Long id, Long idPedido, Long idEmpresa) {
		itemPedidoRepository.deleteById(id, idPedido, idEmpresa);
	}

	public List<ItemPedido> getFindAllByPedido(Long idPedido, Long idEmpresa) {
		return itemPedidoRepository.findAllByPedido(idPedido, idEmpresa);
	}

	public List<ItemPedido> getBuscaPorNomePorPedido(String nome, Long idPedido, Long idEmpresa) {
		return itemPedidoRepository.buscaPorNomePorPedido(nome, idPedido, idEmpresa);
	}

	public boolean existeItemPedidoPorNomePorPedido(String nome, Long idPedido, Long idEmpresa) {
		return itemPedidoRepository.existePorNomePorPedido(nome, idPedido, idEmpresa);
	}

	public boolean existeItemPedidoPorNomeDiferenteIdPorPedido(Long id, String nome, Long idPedido, Long idEmpresa) {
		return itemPedidoRepository.existePorNomeDiferenteIdPorPedido(id, nome, idPedido, idEmpresa);
	}

	@Transactional
	public void deleteItemPedidoByIdAndPedidoMethod(Long id, Long idPedido, Long idEmpresa) {
		itemPedidoRepository.deleteByIdAndPedido(id, idPedido, idEmpresa);
	}

	public Page<ItemPedido> listarItensPedidoPaginado(Long empresaId, Pageable pageable) {
		return itemPedidoRepository.listarPaginado(empresaId, pageable);
	}

	public long totalItensPedido(Long empresaId) {
		return itemPedidoRepository.total(empresaId);
	}

	public Optional<ItemPedido> buscarItemPedidoPorId(Long id, Long empresaId) {
		return itemPedidoRepository.buscarPorId(id, empresaId);
	}

	public List<ItemPedido> buscarItensPedidoPorIds(Iterable<Long> ids, Long empresaId) {
		return itemPedidoRepository.buscarPorIds(ids, empresaId);
	}

	public boolean existeItemPedidoPorId(Long id, Long empresaId) {
		return itemPedidoRepository.existePorId(id, empresaId);
	}

	public List<ItemPedido> listarItensPedido(Long empresaId) {
		return itemPedidoRepository.listar(empresaId);
	}

	@Transactional
	public long deletarItensPedidoPorIds(Iterable<Long> ids, Long empresaId) {
		return itemPedidoRepository.deletarAllPorIds(ids, empresaId);
	}

	@Transactional
	public long deletarTodosItensPedido(Long empresaId) {
		return itemPedidoRepository.deletarAll(empresaId);
	}

	private ItemPedidoDTO converterParaDto(ItemPedido item) {
		ItemPedidoDTO dto = new ItemPedidoDTO();
		dto.setId(item.getId());
		dto.setPedidoId(item.getPedido().getId());
		dto.setProdutoId(item.getProduto().getId());
		dto.setProdutoNome(item.getProduto().getNome());
		dto.setQuantidade(item.getQuantidade());
		/* O preço do produto pode mudar depois; o unitário do item vem do subtotal gravado */
		dto.setPrecoUnitario(item.getSubTotal().divide(BigDecimal.valueOf(item.getQuantidade()), 2, RoundingMode.HALF_UP));
		dto.setDesconto(item.getDesconto());
		dto.setSubTotal(item.getSubTotal());
		dto.setTotal(item.getTotal());
		dto.setEmpresaId(item.getEmpresa().getId());
		return dto;
	}

	private List<ItemPedidoDTO> converterListaParaDto(List<ItemPedido> itens) {
		return itens.stream().map(this::converterParaDto).toList();
	}

}
