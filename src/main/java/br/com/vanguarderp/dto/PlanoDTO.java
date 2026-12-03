package br.com.vanguarderp.dto;

import br.com.vanguarderp.enums.TipoPlano;

public class PlanoDTO {

	private Long id;

	private String nome;

	private String descricao;

	private Boolean ativo;

	private Double valorMensal;

	private Integer limiteUsuario;

	private Integer limiteCliente;

	private TipoPlano tipoPlano;

	public PlanoDTO() {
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

	public Boolean getAtivo() {
		return ativo;
	}

	public void setAtivo(Boolean ativo) {
		this.ativo = ativo;
	}

	public Double getValorMensal() {
		return valorMensal;
	}

	public void setValorMensal(Double valorMensal) {
		this.valorMensal = valorMensal;
	}

	public Integer getLimiteUsuario() {
		return limiteUsuario;
	}

	public void setLimiteUsuario(Integer limiteUsuario) {
		this.limiteUsuario = limiteUsuario;
	}

	public Integer getLimiteCliente() {
		return limiteCliente;
	}

	public void setLimiteCliente(Integer limiteCliente) {
		this.limiteCliente = limiteCliente;
	}

	public TipoPlano getTipoPlano() {
		return tipoPlano;
	}

	public void setTipoPlano(TipoPlano tipoPlano) {
		this.tipoPlano = tipoPlano;
	}
}
