package br.com.vanguarderp.dto;

import java.time.LocalDate;

import br.com.vanguarderp.enums.TipoPessoa;

import org.hibernate.validator.constraints.br.CNPJ;
import org.hibernate.validator.constraints.br.CNPJ.Format;
import org.hibernate.validator.constraints.br.CPF;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class PessoaDTO {

	private Long id;

	@NotBlank(message = "Nome da pessoa deve ser informado!")
	@Size(max = 150, message = "Nome deve ter no máximo 150 caracteres!")
	private String nome;

	@Size(max = 150, message = "Razão social deve ter no máximo 150 caracteres!")
	private String razaoSocial;

	@Size(max = 150, message = "Nome fantasia deve ter no máximo 150 caracteres!")
	private String nomeFantasia;

	@Size(max = 20, message = "Inscrição estadual deve ter no máximo 20 caracteres!")
	private String inscricaoEstadual;

	@CNPJ(format = Format.ALPHANUMERIC, message = "Informe o CNPJ corretamente!")
	@Size(max = 20, message = "CNPJ deve ter no máximo 20 caracteres!")
	private String cnpj;

	@NotBlank(message = "Número de telefone deve ser informado!")
	@Size(max = 30, message = "Telefone deve ter no máximo 30 caracteres!")
	private String telefone;

	@NotBlank(message = "CPF deve ser informado!")
	@CPF(message = "Informe o CPF corretamente!")
	@Size(max = 20, message = "CPF deve ter no máximo 20 caracteres!")
	private String cpf;

	@NotBlank(message = "E-mail deve ser informado!")
	@Email(message = "Informe o Email corretamente!")
	@Size(max = 150, message = "E-mail deve ter no máximo 150 caracteres!")
	private String email;

	@NotNull(message = "O tipo de pessoa deve ser informado!")
	private TipoPessoa tipoPessoa;

	private Boolean ativo;

	private LocalDate dataCadastro;

	private String observacao;

	@NotBlank(message = "O CEP deve ser informado!")
	@Size(max = 20, message = "CEP deve ter no máximo 20 caracteres!")
	private String cep;

	@NotBlank(message = "O nome da rua deve ser informado!")
	@Size(max = 200, message = "Logradouro deve ter no máximo 200 caracteres!")
	private String logradouro;

	@NotBlank(message = "O bairro deve ser informado!")
	@Size(max = 200, message = "Bairro deve ter no máximo 200 caracteres!")
	private String bairro;

	@NotBlank(message = "O estado deve ser informado!")
	@Size(max = 50, message = "Estado deve ter no máximo 50 caracteres!")
	private String estado;

	@NotBlank(message = "A cidade deve ser informada!")
	@Size(max = 200, message = "Cidade deve ter no máximo 200 caracteres!")
	private String cidade;

	@NotBlank(message = "O país deve ser informado!")
	@Size(max = 60, message = "País deve ter no máximo 60 caracteres!")
	private String pais;

	@Size(max = 250, message = "Complemento deve ter no máximo 250 caracteres!")
	private String complemento;

	private Long empresaId;

	public PessoaDTO() {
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

	public String getRazaoSocial() {
		return razaoSocial;
	}

	public void setRazaoSocial(String razaoSocial) {
		this.razaoSocial = razaoSocial;
	}

	public String getNomeFantasia() {
		return nomeFantasia;
	}

	public void setNomeFantasia(String nomeFantasia) {
		this.nomeFantasia = nomeFantasia;
	}

	public String getInscricaoEstadual() {
		return inscricaoEstadual;
	}

	public void setInscricaoEstadual(String inscricaoEstadual) {
		this.inscricaoEstadual = inscricaoEstadual;
	}

	public String getCnpj() {
		return cnpj;
	}

	/* Pessoa física manda cnpj vazio: vira null antes do @CNPJ validar (e não colide no unique do banco) */
	public void setCnpj(String cnpj) {
		this.cnpj = (cnpj == null || cnpj.isBlank()) ? null : cnpj;
	}

	public String getTelefone() {
		return telefone;
	}

	public void setTelefone(String telefone) {
		this.telefone = telefone;
	}

	public String getCpf() {
		return cpf;
	}

	public void setCpf(String cpf) {
		this.cpf = cpf;
	}

	public String getEmail() {
		return email;
	}

	public void setEmail(String email) {
		this.email = email;
	}

	public TipoPessoa getTipoPessoa() {
		return tipoPessoa;
	}

	public void setTipoPessoa(TipoPessoa tipoPessoa) {
		this.tipoPessoa = tipoPessoa;
	}

	public Boolean getAtivo() {
		return ativo;
	}

	public void setAtivo(Boolean ativo) {
		this.ativo = ativo;
	}

	public LocalDate getDataCadastro() {
		return dataCadastro;
	}

	public void setDataCadastro(LocalDate dataCadastro) {
		this.dataCadastro = dataCadastro;
	}

	public String getObservacao() {
		return observacao;
	}

	public void setObservacao(String observacao) {
		this.observacao = observacao;
	}

	public String getCep() {
		return cep;
	}

	public void setCep(String cep) {
		this.cep = cep;
	}

	public String getLogradouro() {
		return logradouro;
	}

	public void setLogradouro(String logradouro) {
		this.logradouro = logradouro;
	}

	public String getBairro() {
		return bairro;
	}

	public void setBairro(String bairro) {
		this.bairro = bairro;
	}

	public String getEstado() {
		return estado;
	}

	public void setEstado(String estado) {
		this.estado = estado;
	}

	public String getCidade() {
		return cidade;
	}

	public void setCidade(String cidade) {
		this.cidade = cidade;
	}

	public String getPais() {
		return pais;
	}

	public void setPais(String pais) {
		this.pais = pais;
	}

	public String getComplemento() {
		return complemento;
	}

	public void setComplemento(String complemento) {
		this.complemento = complemento;
	}

	public Long getEmpresaId() {
		return empresaId;
	}

	public void setEmpresaId(Long empresaId) {
		this.empresaId = empresaId;
	}
}
