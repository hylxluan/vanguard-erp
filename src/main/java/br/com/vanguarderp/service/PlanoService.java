package br.com.vanguarderp.service;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.vanguarderp.dto.AlterarValorPlanoDTO;
import br.com.vanguarderp.dto.PlanoDTO;
import br.com.vanguarderp.exceptions.MsgApiException;
import br.com.vanguarderp.model.Plano;
import br.com.vanguarderp.repository.PlanoRepository;

@Service
@Transactional(readOnly = true)
public class PlanoService {

	@Autowired
	private PlanoRepository planoRepository;

	public List<PlanoDTO> listarPlanosDto() {
		return planoRepository.findAll().stream().map(this::converterParaDto).toList();
	}

	public PlanoDTO buscarPlanoDtoPorId(Long id) {
		return converterParaDto(planoRepository.buscarPorId(id, null)
				.orElseThrow(() -> new MsgApiException("Plano não encontrado.")));
	}

	public List<PlanoDTO> buscarPlanosDtoPorNome(String nome) {
		return planoRepository.buscaPorNome(nome).stream().map(this::converterParaDto).toList();
	}

	@Transactional
	public PlanoDTO alterarValorPlano(AlterarValorPlanoDTO dto) {
		Plano plano = planoRepository.buscarPorId(dto.getIdPlano(), null)
				.orElseThrow(() -> new MsgApiException("Plano não encontrado."));

		plano.setValorMensal(dto.getValorMensal());

		return converterParaDto(planoRepository.saveAndFlush(plano));
	}

	public List<Plano> getAllPlanos() {
		return planoRepository.findAll();
	}

	public List<Plano> getBuscaPorNome(String nome) {
		return planoRepository.buscaPorNome(nome);
	}

	public boolean existePlanoPorNome(String nome) {
		return planoRepository.existePorNome(nome);
	}

	public boolean existePlanoPorNomeDiferenteId(Long id, String nome) {
		return planoRepository.existePorNomeDiferenteId(id, nome);
	}

	@Transactional
	public void deletePlanoById(Long id) {
		planoRepository.deleteById(id);
	}

	private PlanoDTO converterParaDto(Plano plano) {
		PlanoDTO dto = new PlanoDTO();
		dto.setId(plano.getId());
		dto.setNome(plano.getNome());
		dto.setDescricao(plano.getDescricao());
		dto.setAtivo(plano.getAtivo());
		dto.setValorMensal(plano.getValorMensal());
		dto.setLimiteUsuario(plano.getLimiteUsuario());
		dto.setLimiteCliente(plano.getLimiteCliente());
		dto.setTipoPlano(plano.getTipoPlano());
		return dto;
	}

}
