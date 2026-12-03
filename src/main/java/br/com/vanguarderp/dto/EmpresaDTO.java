package br.com.vanguarderp.dto;

import java.time.LocalDate;

import br.com.vanguarderp.enums.TipoPlano;

import jakarta.validation.constraints.NotBlank;

public class EmpresaDTO {

	private Long id;

	private String nome;

	private String nomeFantasia;

	private String cnpj;

	private Long pessoaId;

	private Long planoId;

	private String planoNome;

	private TipoPlano tipoPlano;

	private Boolean planoAtivo;

	private Boolean bloqueio;

	private LocalDate vigenciaPlano;

	@NotBlank(message = "A logo marca deve ser informada!")
	private String logoMarca;

	private Integer totalUsuarios;

	private Integer totalCliente;

	public EmpresaDTO() {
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

	public String getNomeFantasia() {
		return nomeFantasia;
	}

	public void setNomeFantasia(String nomeFantasia) {
		this.nomeFantasia = nomeFantasia;
	}

	public String getCnpj() {
		return cnpj;
	}

	public void setCnpj(String cnpj) {
		this.cnpj = cnpj;
	}

	public Long getPessoaId() {
		return pessoaId;
	}

	public void setPessoaId(Long pessoaId) {
		this.pessoaId = pessoaId;
	}

	public Long getPlanoId() {
		return planoId;
	}

	public void setPlanoId(Long planoId) {
		this.planoId = planoId;
	}

	public String getPlanoNome() {
		return planoNome;
	}

	public void setPlanoNome(String planoNome) {
		this.planoNome = planoNome;
	}

	public TipoPlano getTipoPlano() {
		return tipoPlano;
	}

	public void setTipoPlano(TipoPlano tipoPlano) {
		this.tipoPlano = tipoPlano;
	}

	public Boolean getPlanoAtivo() {
		return planoAtivo;
	}

	public void setPlanoAtivo(Boolean planoAtivo) {
		this.planoAtivo = planoAtivo;
	}

	public Boolean getBloqueio() {
		return bloqueio;
	}

	public void setBloqueio(Boolean bloqueio) {
		this.bloqueio = bloqueio;
	}

	public LocalDate getVigenciaPlano() {
		return vigenciaPlano;
	}

	public void setVigenciaPlano(LocalDate vigenciaPlano) {
		this.vigenciaPlano = vigenciaPlano;
	}

	public String getLogoMarca() {
		return logoMarca;
	}

	public void setLogoMarca(String logoMarca) {
		this.logoMarca = logoMarca;
	}

	public Integer getTotalUsuarios() {
		return totalUsuarios;
	}

	public void setTotalUsuarios(Integer totalUsuarios) {
		this.totalUsuarios = totalUsuarios;
	}

	public Integer getTotalCliente() {
		return totalCliente;
	}

	public void setTotalCliente(Integer totalCliente) {
		this.totalCliente = totalCliente;
	}
}
