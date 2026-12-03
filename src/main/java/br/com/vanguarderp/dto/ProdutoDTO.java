package br.com.vanguarderp.dto;

import br.com.vanguarderp.enums.UnidadeMedida;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

public class ProdutoDTO {

	private Long id;

	@NotBlank(message = "Nome do produto deve ser informado!")
	@Size(max = 150, message = "Nome do produto deve ter no máximo 150 caracteres!")
	private String nome;

	@Size(max = 150, message = "Descrição deve ter no máximo 150 caracteres!")
	private String descricao;

	@NotBlank(message = "Imagem do produto deve ser informada!")
	private String imagem;

	@NotNull(message = "Unidade de medida do produto deve ser informada!")
	private UnidadeMedida unidadeMedida;

	@NotNull(message = "Preço do produto deve ser informado!")
	@PositiveOrZero(message = "Preço do produto não pode ser negativo!")
	private Double preco;

	@NotNull(message = "Estoque do produto deve ser informado!")
	@PositiveOrZero(message = "Estoque do produto não pode ser negativo!")
	private Double estoque;

	@NotNull(message = "Estoque mínimo do produto deve ser informado!")
	@DecimalMin(value = "1.0", message = "Estoque mínimo deve ser de pelo menos 1!")
	private Double estoqueMin;

	@Size(max = 255, message = "SKU deve ter no máximo 255 caracteres!")
	private String sku;

	@NotBlank(message = "Código de barra deve ser informado!")
	@Size(max = 255, message = "Código de barra deve ter no máximo 255 caracteres!")
	private String codigoBarra;

	@NotNull(message = "Categoria do produto deve ser informada!")
	private Long categoriaId;

	private String categoriaNome;

	private Long empresaId;

	public ProdutoDTO() {
	}

	public Long getId() {
		return id;
	}

	public void setId(Long id) {
		this.id = id;
	}

	public String getNome() {
		return nome;
	}

	public void setNome(String nome) {
		this.nome = nome;
	}

	public String getDescricao() {
		return descricao;
	}

	public void setDescricao(String descricao) {
		this.descricao = descricao;
	}

	public String getImagem() {
		return imagem;
	}

	public void setImagem(String imagem) {
		this.imagem = imagem;
	}

	public UnidadeMedida getUnidadeMedida() {
		return unidadeMedida;
	}

	public void setUnidadeMedida(UnidadeMedida unidadeMedida) {
		this.unidadeMedida = unidadeMedida;
	}

	public Double getPreco() {
		return preco;
	}

	public void setPreco(Double preco) {
		this.preco = preco;
	}

	public Double getEstoque() {
		return estoque;
	}

	public void setEstoque(Double estoque) {
		this.estoque = estoque;
	}

	public Double getEstoqueMin() {
		return estoqueMin;
	}

	public void setEstoqueMin(Double estoqueMin) {
		this.estoqueMin = estoqueMin;
	}

	public String getSku() {
		return sku;
	}

	public void setSku(String sku) {
		this.sku = sku;
	}

	public String getCodigoBarra() {
		return codigoBarra;
	}

	public void setCodigoBarra(String codigoBarra) {
		this.codigoBarra = codigoBarra;
	}

	public Long getCategoriaId() {
		return categoriaId;
	}

	public void setCategoriaId(Long categoriaId) {
		this.categoriaId = categoriaId;
	}

	public String getCategoriaNome() {
		return categoriaNome;
	}

	public void setCategoriaNome(String categoriaNome) {
		this.categoriaNome = categoriaNome;
	}

	public Long getEmpresaId() {
		return empresaId;
	}

	public void setEmpresaId(Long empresaId) {
		this.empresaId = empresaId;
	}
}
