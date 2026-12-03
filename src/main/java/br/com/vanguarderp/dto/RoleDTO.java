package br.com.vanguarderp.dto;

public class RoleDTO {

	private Long id;

	private String acesso;

	public RoleDTO() {
	}

	public Long getId() {
		return id;
	}

	public void setId(Long id) {
		this.id = id;
	}

	public String getAcesso() {
		return acesso;
	}

	public void setAcesso(String acesso) {
		this.acesso = acesso;
	}
}
