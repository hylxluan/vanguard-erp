package br.com.vanguarderp.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public class AlterarValorPlanoDTO {

	@NotNull(message = "O plano deve ser informado!")
	private Long idPlano;

	@NotNull(message = "O valor mensal não pode ser nulo!")
	@Min(value = 49, message = "O valor mínimo mensal do plano deve ser de R$49,00 reais!")
	@Max(value = 299, message = "O valor máximo mensal do plano deve ser de R$299,00 reais!")
	private Double valorMensal;

	public AlterarValorPlanoDTO() {
	}

	public Long getIdPlano() {
		return idPlano;
	}

	public void setIdPlano(Long idPlano) {
		this.idPlano = idPlano;
	}

	public Double getValorMensal() {
		return valorMensal;
	}

	public void setValorMensal(Double valorMensal) {
		this.valorMensal = valorMensal;
	}
}
