package br.com.vanguarderp.dto;

import java.time.LocalDate;

import br.com.vanguarderp.enums.PrioridadeChamado;
import br.com.vanguarderp.enums.StatusChamado;
import br.com.vanguarderp.enums.TipoChamado;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class ChamadoDTO {

	private Long id;

	@NotBlank(message = "O título deve ser informado!")
	@Size(max = 150, message = "Título deve ter no máximo 150 caracteres!")
	private String titulo;

	@NotBlank(message = "A descrição deve ser informada!")
	private String descricao;

	@NotNull(message = "O tipo de chamado deve ser informado!")
	private TipoChamado tipoChamado;

	private StatusChamado status;

	@NotNull(message = "A prioridade deve ser informada!")
	private PrioridadeChamado prioridade;

	private LocalDate dataAbertura;

	private LocalDate dataFechamento;

	@NotNull(message = "O atendente deve ser informado!")
	private Long atendenteId;

	private String atendenteNome;

	@NotNull(message = "O cliente deve ser informado!")
	private Long clienteId;

	private String clienteNome;

	private Long usuarioAberturaId;

	private Long usuarioFechamentoId;

	private Long empresaId;

	public ChamadoDTO() {
	}

	public Long getId() {
		return id;
	}

	public void setId(Long id) {
		this.id = id;
	}

	public String getTitulo() {
		return titulo;
	}

	public void setTitulo(String titulo) {
		this.titulo = titulo;
	}

	public String getDescricao() {
		return descricao;
	}

	public void setDescricao(String descricao) {
		this.descricao = descricao;
	}

	public TipoChamado getTipoChamado() {
		return tipoChamado;
	}

	public void setTipoChamado(TipoChamado tipoChamado) {
		this.tipoChamado = tipoChamado;
	}

	public StatusChamado getStatus() {
		return status;
	}

	public void setStatus(StatusChamado status) {
		this.status = status;
	}

	public PrioridadeChamado getPrioridade() {
		return prioridade;
	}

	public void setPrioridade(PrioridadeChamado prioridade) {
		this.prioridade = prioridade;
	}

	public LocalDate getDataAbertura() {
		return dataAbertura;
	}

	public void setDataAbertura(LocalDate dataAbertura) {
		this.dataAbertura = dataAbertura;
	}

	public LocalDate getDataFechamento() {
		return dataFechamento;
	}

	public void setDataFechamento(LocalDate dataFechamento) {
		this.dataFechamento = dataFechamento;
	}

	public Long getAtendenteId() {
		return atendenteId;
	}

	public void setAtendenteId(Long atendenteId) {
		this.atendenteId = atendenteId;
	}

	public String getAtendenteNome() {
		return atendenteNome;
	}

	public void setAtendenteNome(String atendenteNome) {
		this.atendenteNome = atendenteNome;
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

	public Long getUsuarioAberturaId() {
		return usuarioAberturaId;
	}

	public void setUsuarioAberturaId(Long usuarioAberturaId) {
		this.usuarioAberturaId = usuarioAberturaId;
	}

	public Long getUsuarioFechamentoId() {
		return usuarioFechamentoId;
	}

	public void setUsuarioFechamentoId(Long usuarioFechamentoId) {
		this.usuarioFechamentoId = usuarioFechamentoId;
	}

	public Long getEmpresaId() {
		return empresaId;
	}

	public void setEmpresaId(Long empresaId) {
		this.empresaId = empresaId;
	}
}
