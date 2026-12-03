package br.com.vanguarderp.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.vanguarderp.dto.MovimentacaoProdutoDTO;
import br.com.vanguarderp.enums.TipoMovimentacaoProduto;
import br.com.vanguarderp.exceptions.MsgApiException;
import br.com.vanguarderp.model.MovimentacaoProduto;
import br.com.vanguarderp.model.Pedido;
import br.com.vanguarderp.model.Produto;
import br.com.vanguarderp.repository.MovimentacaoProdutoRepository;
import br.com.vanguarderp.repository.PedidoRepository;
import br.com.vanguarderp.repository.ProdutoRepository;
import br.com.vanguarderp.util.PaginacaoUtil;

/**
 * Cada movimentação altera o estoque do produto: ENTRADA_* soma, SAIDA_* subtrai e
 * RESERVA_ESTOQUE / LIBERACAO_RESERVA não mexem no saldo. Atualizar e deletar estornam
 * o efeito anterior antes de aplicar o novo, para o estoque nunca ficar dessincronizado.
 */
@Service
@Transactional(readOnly = true)
public class MovimentacaoProdutoService {

	private static final Map<String, String> CAMPOS_ORDENACAO = Map.of(
			"id", "id",
			"dataMovimento", "dataMovimento",
			"tipo", "tipoMovimentacaoProduto",
			"quantidade", "quantidade",
			"produto", "produto.nome");

	private static final String CAMPOS_PERMITIDOS = "id, dataMovimento, tipo, quantidade ou produto";

	@Autowired
	private MovimentacaoProdutoRepository movimentacaoProdutoRepository;

	@Autowired
	private ProdutoRepository produtoRepository;

	@Autowired
	private PedidoRepository pedidoRepository;

	@Autowired
	private UsuarioLogadoService usuarioLogadoService;

	@Transactional
	public MovimentacaoProdutoDTO salvarMovimentacao(MovimentacaoProdutoDTO dto) {
		Long idEmpresa = usuarioLogadoService.getIdEmpresaLogada();

		MovimentacaoProduto movimentacao = new MovimentacaoProduto();
		movimentacao.setEmpresa(usuarioLogadoService.getEmpresaLogada());
		preencher(movimentacao, dto, idEmpresa);

		aplicarNoEstoque(movimentacao.getProduto(), movimentacao.getTipoMovimentacaoProduto(), movimentacao.getQuantidade());

		return converterParaDto(movimentacaoProdutoRepository.saveAndFlush(movimentacao));
	}

	@Transactional
	public MovimentacaoProdutoDTO atualizarMovimentacao(MovimentacaoProdutoDTO dto) {
		if (dto.getId() == null) {
			throw new MsgApiException("Informe o id da movimentação que será atualizada.");
		}

		Long idEmpresa = usuarioLogadoService.getIdEmpresaLogada();

		MovimentacaoProduto movimentacao = movimentacaoProdutoRepository.buscarPorId(dto.getId(), idEmpresa)
				.orElseThrow(() -> new MsgApiException("Movimentação de produto não encontrada para a empresa logada."));

		estornarDoEstoque(movimentacao.getProduto(), movimentacao.getTipoMovimentacaoProduto(), movimentacao.getQuantidade());

		preencher(movimentacao, dto, idEmpresa);
		aplicarNoEstoque(movimentacao.getProduto(), movimentacao.getTipoMovimentacaoProduto(), movimentacao.getQuantidade());

		return converterParaDto(movimentacaoProdutoRepository.saveAndFlush(movimentacao));
	}

	@Transactional
	public void deletarMovimentacao(Long id, Long idEmpresa) {
		MovimentacaoProduto movimentacao = movimentacaoProdutoRepository.buscarPorId(id, idEmpresa)
				.orElseThrow(() -> new MsgApiException("Movimentação de produto não encontrada para a empresa logada, portanto não pode ser deletada."));

		estornarDoEstoque(movimentacao.getProduto(), movimentacao.getTipoMovimentacaoProduto(), movimentacao.getQuantidade());
		produtoRepository.saveAndFlush(movimentacao.getProduto());

		movimentacaoProdutoRepository.deleteById(id, idEmpresa);
	}

	private void preencher(MovimentacaoProduto movimentacao, MovimentacaoProdutoDTO dto, Long idEmpresa) {
		Produto produto = produtoRepository.buscarPorId(dto.getProdutoId(), idEmpresa)
				.orElseThrow(() -> new MsgApiException("Produto não encontrado para a empresa logada."));

		Pedido pedido = null;
		if (dto.getPedidoId() != null) {
			pedido = pedidoRepository.buscarPorId(dto.getPedidoId(), idEmpresa)
					.orElseThrow(() -> new MsgApiException("Pedido não encontrado para a empresa logada."));
		}

		movimentacao.setProduto(produto);
		movimentacao.setPedido(pedido);
		movimentacao.setTipoMovimentacaoProduto(dto.getTipoMovimentacaoProduto());
		movimentacao.setQuantidade(dto.getQuantidade());
		movimentacao.setValorPreco(dto.getValorPreco() != null ? dto.getValorPreco() : BigDecimal.valueOf(produto.getPreco()));
		movimentacao.setDataMovimento(dto.getDataMovimento() != null ? dto.getDataMovimento() : LocalDate.now());
	}

	private void aplicarNoEstoque(Produto produto, TipoMovimentacaoProduto tipo, Double quantidade) {
		if (tipo.isEntrada()) {
			produto.setEstoque(produto.getEstoque() + quantidade);
		} else if (tipo.isSaida()) {
			if (produto.getEstoque() < quantidade) {
				throw new MsgApiException("Estoque insuficiente para o produto " + produto.getNome()
						+ ". Disponível: " + produto.getEstoque() + ", solicitado: " + quantidade + ".");
			}
			produto.setEstoque(produto.getEstoque() - quantidade);
		}
	}

	private void estornarDoEstoque(Produto produto, TipoMovimentacaoProduto tipo, Double quantidade) {
		if (tipo.isEntrada()) {
			if (produto.getEstoque() < quantidade) {
				throw new MsgApiException("Não é possível estornar esta entrada: o produto " + produto.getNome()
						+ " já não tem estoque suficiente (" + produto.getEstoque() + ").");
			}
			produto.setEstoque(produto.getEstoque() - quantidade);
		} else if (tipo.isSaida()) {
			produto.setEstoque(produto.getEstoque() + quantidade);
		}
	}

	public List<MovimentacaoProdutoDTO> listarMovimentacoesDto(Long empresaId) {
		return converterListaParaDto(movimentacaoProdutoRepository.listar(empresaId));
	}

	public List<MovimentacaoProdutoDTO> listarMovimentacoesPaginadoDto(Long empresaId, int page, int size, String sort, String direction) {
		Pageable pageable = PaginacaoUtil.criarPageable(page, size, sort, direction, CAMPOS_ORDENACAO, CAMPOS_PERMITIDOS);
		return converterListaParaDto(movimentacaoProdutoRepository.listarPaginado(empresaId, pageable).getContent());
	}

	public MovimentacaoProdutoDTO buscarMovimentacaoDtoPorId(Long id, Long empresaId) {
		return converterParaDto(movimentacaoProdutoRepository.buscarPorId(id, empresaId)
				.orElseThrow(() -> new MsgApiException("Movimentação de produto não encontrada para a empresa logada.")));
	}

	public List<MovimentacaoProdutoDTO> listarMovimentacoesDoProdutoDto(Long idProduto, Long idEmpresa) {
		if (!produtoRepository.existePorId(idProduto, idEmpresa)) {
			throw new MsgApiException("Produto não encontrado para a empresa logada.");
		}
		return converterListaParaDto(movimentacaoProdutoRepository.findAllByProduto(idProduto, idEmpresa));
	}

	public List<MovimentacaoProdutoDTO> listarMovimentacoesDoPedidoDto(Long idPedido, Long idEmpresa) {
		if (!pedidoRepository.existePorId(idPedido, idEmpresa)) {
			throw new MsgApiException("Pedido não encontrado para a empresa logada.");
		}
		return converterListaParaDto(movimentacaoProdutoRepository.findAllByPedido(idPedido, idEmpresa));
	}

	public List<MovimentacaoProduto> getAllMovimentacoesProduto(Long idEmpresa) {
		return movimentacaoProdutoRepository.findAll(idEmpresa);
	}

	public List<MovimentacaoProduto> getBuscaPorNome(String nome, Long idEmpresa) {
		return movimentacaoProdutoRepository.buscaPorNome(nome, idEmpresa);
	}

	public boolean existeMovimentacaoProdutoPorNome(String nome, Long idEmpresa) {
		return movimentacaoProdutoRepository.existePorNome(nome, idEmpresa);
	}

	public boolean existeMovimentacaoProdutoPorNomeDiferenteId(Long id, String nome, Long idEmpresa) {
		return movimentacaoProdutoRepository.existePorNomeDiferenteId(id, nome, idEmpresa);
	}

	@Transactional
	public void deleteMovimentacaoProdutoByIdAndEmpresa(Long id, Long idEmpresa) {
		movimentacaoProdutoRepository.deleteById(id, idEmpresa);
	}

	public List<MovimentacaoProduto> getFindAllByPedido(Long idPedido, Long idEmpresa) {
		return movimentacaoProdutoRepository.findAllByPedido(idPedido, idEmpresa);
	}

	public List<MovimentacaoProduto> getBuscaPorNomeByPedido(String nome, Long idPedido, Long idEmpresa) {
		return movimentacaoProdutoRepository.buscaPorNomeByPedido(nome, idPedido, idEmpresa);
	}

	public boolean existeMovimentacaoProdutoPorNomeByPedido(String nome, Long idPedido, Long idEmpresa) {
		return movimentacaoProdutoRepository.existePorNomeByPedido(nome, idPedido, idEmpresa);
	}

	public boolean existeMovimentacaoProdutoPorNomeDiferenteIdByPedido(Long id, String nome, Long idPedido, Long idEmpresa) {
		return movimentacaoProdutoRepository.existePorNomeDiferenteIdByPedido(id, nome, idPedido, idEmpresa);
	}

	@Transactional
	public void deleteMovimentacaoProdutoByIdAndPedido(Long id, Long idPedido, Long idEmpresa) {
		movimentacaoProdutoRepository.deleteByIdAndPedido(id, idPedido, idEmpresa);
	}

	public Page<MovimentacaoProduto> listarMovimentacoesProdutoPaginado(Long empresaId, Pageable pageable) {
		return movimentacaoProdutoRepository.listarPaginado(empresaId, pageable);
	}

	public long totalMovimentacoesProduto(Long empresaId) {
		return movimentacaoProdutoRepository.total(empresaId);
	}

	public Optional<MovimentacaoProduto> buscarMovimentacaoProdutoPorId(Long id, Long empresaId) {
		return movimentacaoProdutoRepository.buscarPorId(id, empresaId);
	}

	public List<MovimentacaoProduto> buscarMovimentacoesProdutoPorIds(Iterable<Long> ids, Long empresaId) {
		return movimentacaoProdutoRepository.buscarPorIds(ids, empresaId);
	}

	public boolean existeMovimentacaoProdutoPorId(Long id, Long empresaId) {
		return movimentacaoProdutoRepository.existePorId(id, empresaId);
	}

	public List<MovimentacaoProduto> listarMovimentacoesProduto(Long empresaId) {
		return movimentacaoProdutoRepository.listar(empresaId);
	}

	@Transactional
	public long deletarMovimentacoesProdutoPorIds(Iterable<Long> ids, Long empresaId) {
		return movimentacaoProdutoRepository.deletarAllPorIds(ids, empresaId);
	}

	@Transactional
	public long deletarTodasMovimentacoesProduto(Long empresaId) {
		return movimentacaoProdutoRepository.deletarAll(empresaId);
	}

	private MovimentacaoProdutoDTO converterParaDto(MovimentacaoProduto movimentacao) {
		MovimentacaoProdutoDTO dto = new MovimentacaoProdutoDTO();
		dto.setId(movimentacao.getId());
		dto.setProdutoId(movimentacao.getProduto().getId());
		dto.setProdutoNome(movimentacao.getProduto().getNome());
		dto.setTipoMovimentacaoProduto(movimentacao.getTipoMovimentacaoProduto());
		dto.setQuantidade(movimentacao.getQuantidade());
		dto.setValorPreco(movimentacao.getValorPreco());
		dto.setDataMovimento(movimentacao.getDataMovimento());
		dto.setPedidoId(movimentacao.getPedido() != null ? movimentacao.getPedido().getId() : null);
		dto.setEstoqueAtualProduto(movimentacao.getProduto().getEstoque());
		dto.setEmpresaId(movimentacao.getEmpresa().getId());
		return dto;
	}

	private List<MovimentacaoProdutoDTO> converterListaParaDto(List<MovimentacaoProduto> lista) {
		return lista.stream().map(this::converterParaDto).toList();
	}

}
