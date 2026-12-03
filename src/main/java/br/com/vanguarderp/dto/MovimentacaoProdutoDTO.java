package br.com.vanguarderp.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

import br.com.vanguarderp.enums.TipoMovimentacaoProduto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

public class MovimentacaoProdutoDTO {

	private Long id;

	@NotNull(message = "O produto deve ser informado!")
	private Long produtoId;

	private String produtoNome;

	@NotNull(message = "O tipo de movimentação deve ser informado!")
	private TipoMovimentacaoProduto tipoMovimentacaoProduto;

	@NotNull(message = "A quantidade deve ser informada!")
	@DecimalMin(value = "0.01", message = "A quantidade deve ser maior que zero!")
	private Double quantidade;

	@PositiveOrZero(message = "O valor/preço não pode ser negativo!")
	private BigDecimal valorPreco;

	private LocalDate dataMovimento;

	private Long pedidoId;

	private Double estoqueAtualProduto;

	private Long empresaId;

	public MovimentacaoProdutoDTO() {
	}

	public Long getId() {
		return id;
	}

	public void setId(Long id) {
		this.id = id;
	}

	public Long getProdutoId() {
		return produtoId;
	}

	public void setProdutoId(Long produtoId) {
		this.produtoId = produtoId;
	}

	public String getProdutoNome() {
		return produtoNome;
	}

	public void setProdutoNome(String produtoNome) {
		this.produtoNome = produtoNome;
	}

	public TipoMovimentacaoProduto getTipoMovimentacaoProduto() {
		return tipoMovimentacaoProduto;
	}

	public void setTipoMovimentacaoProduto(TipoMovimentacaoProduto tipoMovimentacaoProduto) {
		this.tipoMovimentacaoProduto = tipoMovimentacaoProduto;
	}

	public Double getQuantidade() {
		return quantidade;
	}

	public void setQuantidade(Double quantidade) {
		this.quantidade = quantidade;
	}

	public BigDecimal getValorPreco() {
		return valorPreco;
	}

	public void setValorPreco(BigDecimal valorPreco) {
		this.valorPreco = valorPreco;
	}

	public LocalDate getDataMovimento() {
		return dataMovimento;
	}

	public void setDataMovimento(LocalDate dataMovimento) {
		this.dataMovimento = dataMovimento;
	}

	public Long getPedidoId() {
		return pedidoId;
	}

	public void setPedidoId(Long pedidoId) {
		this.pedidoId = pedidoId;
	}

	public Double getEstoqueAtualProduto() {
		return estoqueAtualProduto;
	}

	public void setEstoqueAtualProduto(Double estoqueAtualProduto) {
		this.estoqueAtualProduto = estoqueAtualProduto;
	}

	public Long getEmpresaId() {
		return empresaId;
	}

	public void setEmpresaId(Long empresaId) {
		this.empresaId = empresaId;
	}
}
