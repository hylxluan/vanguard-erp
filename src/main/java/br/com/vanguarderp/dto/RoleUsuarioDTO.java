package br.com.vanguarderp.dto;

import jakarta.validation.constraints.NotNull;

public class RoleUsuarioDTO {

	private Long id;

	@NotNull(message = "O usuário deve ser informado!")
	private Long usuarioId;

	private String login;

	@NotNull(message = "O perfil de acesso deve ser informado!")
	private Long roleId;

	private String acesso;

	public RoleUsuarioDTO() {
	}

	public Long getId() {
		return id;
	}

	public void setId(Long id) {
		this.id = id;
	}

	public Long getUsuarioId() {
		return usuarioId;
	}

	public void setUsuarioId(Long usuarioId) {
		this.usuarioId = usuarioId;
	}

	public String getLogin() {
		return login;
	}

	public void setLogin(String login) {
		this.login = login;
	}

	public Long getRoleId() {
		return roleId;
	}

	public void setRoleId(Long roleId) {
		this.roleId = roleId;
	}

	public String getAcesso() {
		return acesso;
	}

	public void setAcesso(String acesso) {
		this.acesso = acesso;
	}
}
