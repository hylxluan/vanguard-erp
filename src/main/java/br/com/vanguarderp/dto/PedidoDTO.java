package br.com.vanguarderp.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

import br.com.vanguarderp.enums.FormaPagamento;
import br.com.vanguarderp.enums.StatusPedido;
import br.com.vanguarderp.enums.TipoPedido;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

public class PedidoDTO {

	private Long id;

	@NotBlank(message = "O número do pedido deve ser informado!")
	@Size(max = 255, message = "Número do pedido deve ter no máximo 255 caracteres!")
	private String numeroPedido;

	private StatusPedido status;

	@NotNull(message = "O tipo do pedido deve ser informado!")
	private TipoPedido tipoPedido;

	private LocalDate dataPedido;

	@NotNull(message = "A forma de pagamento deve ser informada!")
	private FormaPagamento formaPagamento;

	private LocalDate dataPagamento;

	private LocalDate dataCancelamento;

	private BigDecimal subTotal;

	@PositiveOrZero(message = "O desconto não pode ser negativo!")
	private BigDecimal desconto;

	@PositiveOrZero(message = "O frete não pode ser negativo!")
	private BigDecimal frete;

	@PositiveOrZero(message = "As taxas não podem ser negativas!")
	private BigDecimal taxas;

	private BigDecimal total;

	private String observacao;

	private Long vendedorId;

	private String vendedorNome;

	@NotNull(message = "O cliente deve ser informado!")
	private Long clienteId;

	private String clienteNome;

	private Long empresaId;

	public PedidoDTO() {
	}

	public Long getId() {
		return id;
	}

	public void setId(Long id) {
		this.id = id;
	}

	public String getNumeroPedido() {
		return numeroPedido;
	}

	public void setNumeroPedido(String numeroPedido) {
		this.numeroPedido = numeroPedido;
	}

	public StatusPedido getStatus() {
		return status;
	}

	public void setStatus(StatusPedido status) {
		this.status = status;
	}

	public TipoPedido getTipoPedido() {
		return tipoPedido;
	}

	public void setTipoPedido(TipoPedido tipoPedido) {
		this.tipoPedido = tipoPedido;
	}

	public LocalDate getDataPedido() {
		return dataPedido;
	}

	public void setDataPedido(LocalDate dataPedido) {
		this.dataPedido = dataPedido;
	}

	public FormaPagamento getFormaPagamento() {
		return formaPagamento;
	}

	public void setFormaPagamento(FormaPagamento formaPagamento) {
		this.formaPagamento = formaPagamento;
	}

	public LocalDate getDataPagamento() {
		return dataPagamento;
	}

	public void setDataPagamento(LocalDate dataPagamento) {
		this.dataPagamento = dataPagamento;
	}

	public LocalDate getDataCancelamento() {
		return dataCancelamento;
	}

	public void setDataCancelamento(LocalDate dataCancelamento) {
		this.dataCancelamento = dataCancelamento;
	}

	public BigDecimal getSubTotal() {
		return subTotal;
	}

	public void setSubTotal(BigDecimal subTotal) {
		this.subTotal = subTotal;
	}

	public BigDecimal getDesconto() {
		return desconto;
	}

	public void setDesconto(BigDecimal desconto) {
		this.desconto = desconto;
	}

	public BigDecimal getFrete() {
		return frete;
	}

	public void setFrete(BigDecimal frete) {
		this.frete = frete;
	}

	public BigDecimal getTaxas() {
		return taxas;
	}

	public void setTaxas(BigDecimal taxas) {
		this.taxas = taxas;
	}

	public BigDecimal getTotal() {
		return total;
	}

	public void setTotal(BigDecimal total) {
		this.total = total;
	}

	public String getObservacao() {
		return observacao;
	}

	public void setObservacao(String observacao) {
		this.observacao = observacao;
	}

	public Long getVendedorId() {
		return vendedorId;
	}

	public void setVendedorId(Long vendedorId) {
		this.vendedorId = vendedorId;
	}

	public String getVendedorNome() {
		return vendedorNome;
	}

	public void setVendedorNome(String vendedorNome) {
		this.vendedorNome = vendedorNome;
	}

	public Long getClienteId() {
		return clienteId;
	}

	public void setClienteId(Long clienteId) {
		this.clienteId = clienteId;
	}

	public String getClienteNome() {
		return clienteNome;
	}

	public void setClienteNome(String clienteNome) {
		this.clienteNome = clienteNome;
	}

	public Long getEmpresaId() {
		return empresaId;
	}

	public void setEmpresaId(Long empresaId) {
		this.empresaId = empresaId;
	}
}
