package br.com.vanguarderp.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.vanguarderp.dto.PedidoDTO;
import br.com.vanguarderp.enums.StatusPedido;
import br.com.vanguarderp.exceptions.MsgApiException;
import br.com.vanguarderp.model.Pedido;
import br.com.vanguarderp.model.Usuario;
import br.com.vanguarderp.repository.ItemPedidoRepository;
import br.com.vanguarderp.repository.MovimentacaoProdutoRepository;
import br.com.vanguarderp.repository.PedidoRepository;
import br.com.vanguarderp.repository.UsuarioRepository;
import br.com.vanguarderp.util.PaginacaoUtil;
import br.com.vanguarderp.util.TextoUtil;
import br.com.vanguarderp.util.UsuarioUtil;

@Service
@Transactional(readOnly = true)
public class PedidoService {

	/* Pedido nesses status está encerrado: não aceita alteração nem nos dados nem nos itens */
	public static final Set<StatusPedido> STATUS_ENCERRADOS = EnumSet.of(StatusPedido.CANCELADO, StatusPedido.ENTREGUE);

	private static final Map<String, String> CAMPOS_ORDENACAO = Map.of(
			"id", "id",
			"numeroPedido", "numeroPedido",
			"dataPedido", "dataPedido",
			"status", "status",
			"total", "total");

	private static final String CAMPOS_PERMITIDOS = "id, numeroPedido, dataPedido, status ou total";

	@Autowired
	private PedidoRepository pedidoRepository;

	@Autowired
	private ItemPedidoRepository itemPedidoRepository;

	@Autowired
	private MovimentacaoProdutoRepository movimentacaoProdutoRepository;

	@Autowired
	private UsuarioRepository usuarioRepository;

	@Autowired
	private UsuarioLogadoService usuarioLogadoService;

	@Transactional
	public PedidoDTO salvarPedido(PedidoDTO dto) {
		Long idEmpresa = usuarioLogadoService.getIdEmpresaLogada();

		if (pedidoRepository.existePorNumeroPedidoGlobal(dto.getNumeroPedido(), null)) {
			throw new MsgApiException("Já existe um pedido com este número.");
		}

		StatusPedido status = dto.getStatus() == null ? StatusPedido.PENDENTE : dto.getStatus();
		if (STATUS_ENCERRADOS.contains(status)) {
			throw new MsgApiException("Um pedido novo não pode ser cadastrado como cancelado ou entregue.");
		}

		Pedido pedido = new Pedido();
		pedido.setEmpresa(usuarioLogadoService.getEmpresaLogada());
		pedido.setStatus(status);
		pedido.setDataPedido(dto.getDataPedido() == null ? LocalDate.now() : dto.getDataPedido());
		preencherEValidar(pedido, dto, idEmpresa);

		pedido.setSubTotal(BigDecimal.ZERO.setScale(2));
		calcularTotal(pedido);

		return converterParaDto(pedidoRepository.saveAndFlush(pedido));
	}

	@Transactional
	public PedidoDTO atualizarPedido(PedidoDTO dto) {
		if (dto.getId() == null) {
			throw new MsgApiException("Informe o id do pedido que será atualizado.");
		}

		Long idEmpresa = usuarioLogadoService.getIdEmpresaLogada();

		Pedido pedido = pedidoRepository.buscarPorId(dto.getId(), idEmpresa)
				.orElseThrow(() -> new MsgApiException("Pedido não encontrado para a empresa logada."));

		if (STATUS_ENCERRADOS.contains(pedido.getStatus())) {
			throw new MsgApiException("Pedido cancelado ou entregue não pode ser alterado.");
		}

		if (pedidoRepository.existePorNumeroPedidoGlobal(dto.getNumeroPedido(), pedido.getId())) {
			throw new MsgApiException("Já existe outro pedido com este número.");
		}

		if (dto.getStatus() != null) {
			pedido.setStatus(dto.getStatus());
		}

		if (pedido.getStatus() == StatusPedido.CANCELADO && dto.getDataCancelamento() == null) {
			pedido.setDataCancelamento(LocalDate.now());
		} else {
			pedido.setDataCancelamento(dto.getDataCancelamento());
		}

		if (dto.getDataPedido() != null) {
			pedido.setDataPedido(dto.getDataPedido());
		}

		preencherEValidar(pedido, dto, idEmpresa);

		pedido.setSubTotal(itemPedidoRepository.somaTotalPorPedido(pedido.getId(), idEmpresa));
		calcularTotal(pedido);

		return converterParaDto(pedidoRepository.saveAndFlush(pedido));
	}

	private void preencherEValidar(Pedido pedido, PedidoDTO dto, Long idEmpresa) {
		if (dto.getDataPagamento() != null && dto.getDataPagamento().isBefore(pedido.getDataPedido())) {
			throw new MsgApiException("A data de pagamento não pode ser anterior à data do pedido.");
		}

		Long idVendedor = dto.getVendedorId() != null ? dto.getVendedorId() : usuarioLogadoService.getIdUsuarioLogado();

		Usuario vendedor = usuarioRepository.buscarPorId(idVendedor, idEmpresa)
				.orElseThrow(() -> new MsgApiException("Vendedor não encontrado para a empresa logada."));

		Usuario cliente = usuarioRepository.buscarPorId(dto.getClienteId(), idEmpresa)
				.orElseThrow(() -> new MsgApiException("Cliente não encontrado para a empresa logada."));

		pedido.setNumeroPedido(TextoUtil.trim(dto.getNumeroPedido()));
		pedido.setTipoPedido(dto.getTipoPedido());
		pedido.setFormaPagamento(dto.getFormaPagamento());
		pedido.setDataPagamento(dto.getDataPagamento());
		pedido.setDesconto(valorOuZero(dto.getDesconto()));
		pedido.setFrete(valorOuZero(dto.getFrete()));
		pedido.setTaxas(valorOuZero(dto.getTaxas()));
		pedido.setObservacao(dto.getObservacao());
		pedido.setVendedor(vendedor);
		pedido.setCliente(cliente);
	}

	/* Chamado pelo ItemPedidoService sempre que um item entra, muda ou sai do pedido */
	@Transactional
	public void recalcularTotais(Long idPedido, Long idEmpresa) {
		Pedido pedido = pedidoRepository.buscarPorId(idPedido, idEmpresa)
				.orElseThrow(() -> new MsgApiException("Pedido não encontrado para a empresa logada."));

		pedido.setSubTotal(itemPedidoRepository.somaTotalPorPedido(idPedido, idEmpresa));
		calcularTotal(pedido);

		pedidoRepository.saveAndFlush(pedido);
	}

	private void calcularTotal(Pedido pedido) {
		BigDecimal total = pedido.getSubTotal()
				.subtract(valorOuZero(pedido.getDesconto()))
				.add(valorOuZero(pedido.getFrete()))
				.add(valorOuZero(pedido.getTaxas()))
				.setScale(2, RoundingMode.HALF_UP);

		if (total.signum() < 0) {
			throw new MsgApiException("O desconto não pode ser maior que o valor do pedido (subtotal + frete + taxas).");
		}

		pedido.setTotal(total);
	}

	private BigDecimal valorOuZero(BigDecimal valor) {
		return (valor == null ? BigDecimal.ZERO : valor).setScale(2, RoundingMode.HALF_UP);
	}

	@Transactional
	public void deletePedidoByIdAndEmpresa(Long id, Long idEmpresa) {
		Pedido pedido = pedidoRepository.buscarPorId(id, idEmpresa)
				.orElseThrow(() -> new MsgApiException("Pedido não encontrado para a empresa logada, portanto não pode ser deletado."));

		if (pedido.getStatus() == StatusPedido.ENTREGUE) {
			throw new MsgApiException("Pedido entregue não pode ser deletado.");
		}

		if (movimentacaoProdutoRepository.existePorPedido(id, idEmpresa)) {
			throw new MsgApiException("Este pedido possui movimentações de estoque vinculadas e não pode ser deletado.");
		}

		itemPedidoRepository.deleteAllByPedido(id, idEmpresa);
		pedidoRepository.deleteById(id, idEmpresa);
	}

	public List<PedidoDTO> listarPedidosDto(Long empresaId) {
		return converterListaParaDto(pedidoRepository.listar(empresaId));
	}

	public List<PedidoDTO> listarPedidosPaginadoDto(Long empresaId, int page, int size, String sort, String direction) {
		Pageable pageable = PaginacaoUtil.criarPageable(page, size, sort, direction, CAMPOS_ORDENACAO, CAMPOS_PERMITIDOS);
		return converterListaParaDto(pedidoRepository.listarPaginado(empresaId, pageable).getContent());
	}

	public PedidoDTO buscarPedidoDtoPorId(Long id, Long empresaId) {
		return converterParaDto(pedidoRepository.buscarPorId(id, empresaId)
				.orElseThrow(() -> new MsgApiException("Pedido não encontrado para a empresa logada.")));
	}

	public List<PedidoDTO> buscarPedidosDtoPorNumero(String numeroPedido, Long idEmpresa) {
		return converterListaParaDto(pedidoRepository.buscaPorNumeroPedido(numeroPedido, idEmpresa));
	}

	public List<Pedido> getAllPedidos(Long idEmpresa) {
		return pedidoRepository.findAll(idEmpresa);
	}

	public List<Pedido> getBuscaPorNumeroPedido(String numeroPedido, Long idEmpresa) {
		return pedidoRepository.buscaPorNumeroPedido(numeroPedido, idEmpresa);
	}

	public boolean existePedidoPorNumeroPedido(String numeroPedido, Long idEmpresa) {
		return pedidoRepository.existePorNumeroPedido(numeroPedido, idEmpresa);
	}

	public boolean existePedidoPorNumeroPedidoDiferenteId(Long id, String numeroPedido, Long idEmpresa) {
		return pedidoRepository.existePorNumeroPedidoDiferenteId(id, numeroPedido, idEmpresa);
	}

	public Page<Pedido> listarPedidosPaginado(Long empresaId, Pageable pageable) {
		return pedidoRepository.listarPaginado(empresaId, pageable);
	}

	public long totalPedidos(Long empresaId) {
		return pedidoRepository.total(empresaId);
	}

	public Optional<Pedido> buscarPedidoPorId(Long id, Long empresaId) {
		return pedidoRepository.buscarPorId(id, empresaId);
	}

	public List<Pedido> buscarPedidosPorIds(Iterable<Long> ids, Long empresaId) {
		return pedidoRepository.buscarPorIds(ids, empresaId);
	}

	public boolean existePedidoPorId(Long id, Long empresaId) {
		return pedidoRepository.existePorId(id, empresaId);
	}

	public List<Pedido> listarPedidos(Long empresaId) {
		return pedidoRepository.listar(empresaId);
	}

	@Transactional
	public long deletarPedidosPorIds(Iterable<Long> ids, Long empresaId) {
		return pedidoRepository.deletarAllPorIds(ids, empresaId);
	}

	@Transactional
	public long deletarTodosPedidos(Long empresaId) {
		return pedidoRepository.deletarAll(empresaId);
	}

	private PedidoDTO converterParaDto(Pedido pedido) {
		PedidoDTO dto = new PedidoDTO();
		dto.setId(pedido.getId());
		dto.setNumeroPedido(pedido.getNumeroPedido());
		dto.setStatus(pedido.getStatus());
		dto.setTipoPedido(pedido.getTipoPedido());
		dto.setDataPedido(pedido.getDataPedido());
		dto.setFormaPagamento(pedido.getFormaPagamento());
		dto.setDataPagamento(pedido.getDataPagamento());
		dto.setDataCancelamento(pedido.getDataCancelamento());
		dto.setSubTotal(pedido.getSubTotal());
		dto.setDesconto(pedido.getDesconto());
		dto.setFrete(pedido.getFrete());
		dto.setTaxas(pedido.getTaxas());
		dto.setTotal(pedido.getTotal());
		dto.setObservacao(pedido.getObservacao());
		dto.setVendedorId(pedido.getVendedor().getId());
		dto.setVendedorNome(UsuarioUtil.nomeUsuario(pedido.getVendedor()));
		dto.setClienteId(pedido.getCliente().getId());
		dto.setClienteNome(UsuarioUtil.nomeUsuario(pedido.getCliente()));
		dto.setEmpresaId(pedido.getEmpresa().getId());
		return dto;
	}

	private List<PedidoDTO> converterListaParaDto(List<Pedido> pedidos) {
		return pedidos.stream().map(this::converterParaDto).toList();
	}

}
