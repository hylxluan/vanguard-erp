package br.com.vanguarderp.dto;

import java.time.LocalDateTime;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public class MensagemDTO {

	private Long id;

	@NotNull(message = "O chamado deve ser informado!")
	private Long chamadoId;

	@NotBlank(message = "O conteúdo da mensagem não pode ser vazio!")
	private String conteudo;

	private String arquivo;

	private Boolean lida;

	private LocalDateTime dataEnvio;

	private Long atendenteId;

	private Long clienteId;

	private Long empresaId;

	public MensagemDTO() {
	}

	public Long getId() {
		return id;
	}

	public void setId(Long id) {
		this.id = id;
	}

	public Long getChamadoId() {
		return chamadoId;
	}

	public void setChamadoId(Long chamadoId) {
		this.chamadoId = chamadoId;
	}

	public String getConteudo() {
		return conteudo;
	}

	public void setConteudo(String conteudo) {
		this.conteudo = conteudo;
	}

	public String getArquivo() {
		return arquivo;
	}

	public void setArquivo(String arquivo) {
		this.arquivo = arquivo;
	}

	public Boolean getLida() {
		return lida;
	}

	public void setLida(Boolean lida) {
		this.lida = lida;
	}

	public LocalDateTime getDataEnvio() {
		return dataEnvio;
	}

	public void setDataEnvio(LocalDateTime dataEnvio) {
		this.dataEnvio = dataEnvio;
	}

	public Long getAtendenteId() {
		return atendenteId;
	}

	public void setAtendenteId(Long atendenteId) {
		this.atendenteId = atendenteId;
	}

	public Long getClienteId() {
		return clienteId;
	}

	public void setClienteId(Long clienteId) {
		this.clienteId = clienteId;
	}

	public Long getEmpresaId() {
		return empresaId;
	}

	public void setEmpresaId(Long empresaId) {
		this.empresaId = empresaId;
	}
}
