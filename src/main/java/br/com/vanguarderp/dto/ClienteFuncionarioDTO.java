package br.com.vanguarderp.dto;

import br.com.vanguarderp.enums.TipoClienteFuncionario;

import jakarta.validation.constraints.NotNull;

public class ClienteFuncionarioDTO {

	private Long id;

	@NotNull(message = "Informe o tipo de relação da pessoa!")
	private TipoClienteFuncionario tipoClienteFuncionario;

	@NotNull(message = "A pessoa deve ser informada!")
	private Long pessoaId;

	private String pessoaNome;

	private Long usuarioId;

	private Long empresaId;

	public ClienteFuncionarioDTO() {
	}

	public Long getId() {
		return id;
	}

	public void setId(Long id) {
		this.id = id;
	}

	public TipoClienteFuncionario getTipoClienteFuncionario() {
		return tipoClienteFuncionario;
	}

	public void setTipoClienteFuncionario(TipoClienteFuncionario tipoClienteFuncionario) {
		this.tipoClienteFuncionario = tipoClienteFuncionario;
	}

	public Long getPessoaId() {
		return pessoaId;
	}

	public void setPessoaId(Long pessoaId) {
		this.pessoaId = pessoaId;
	}

	public String getPessoaNome() {
		return pessoaNome;
	}

	public void setPessoaNome(String pessoaNome) {
		this.pessoaNome = pessoaNome;
	}

	public Long getUsuarioId() {
		return usuarioId;
	}

	public void setUsuarioId(Long usuarioId) {
		this.usuarioId = usuarioId;
	}

	public Long getEmpresaId() {
		return empresaId;
	}

	public void setEmpresaId(Long empresaId) {
		this.empresaId = empresaId;
	}
}
