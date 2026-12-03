package br.com.vanguarderp.service;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.vanguarderp.dto.EmpresaDTO;
import br.com.vanguarderp.exceptions.MsgApiException;
import br.com.vanguarderp.model.Empresa;
import br.com.vanguarderp.repository.EmpresaRepository;

/**
 * Empresa é o tenant: cada usuário só enxerga e altera a própria empresa.
 * Cadastro, exclusão, plano e bloqueio não são expostos pela API porque dependem
 * de um perfil acima do ROLE_ADMIN da empresa (gestão da plataforma), que ainda não existe.
 */
@Service
@Transactional(readOnly = true)
public class EmpresaService {

	@Autowired
	private EmpresaRepository empresaRepository;

	@Autowired
	private UsuarioLogadoService usuarioLogadoService;

	public EmpresaDTO buscarEmpresaLogadaDto() {
		return converterParaDto(buscarEmpresaLogada());
	}

	@Transactional
	public EmpresaDTO atualizarEmpresaLogada(EmpresaDTO dto) {
		Empresa empresa = buscarEmpresaLogada();

		if (dto.getId() != null && !dto.getId().equals(empresa.getId())) {
			throw new MsgApiException("Só é permitido alterar os dados da própria empresa.", HttpStatus.FORBIDDEN);
		}

		empresa.setLogoMarca(dto.getLogoMarca());

		return converterParaDto(empresaRepository.saveAndFlush(empresa));
	}

	private Empresa buscarEmpresaLogada() {
		Empresa empresa = empresaRepository.buscarPorId(usuarioLogadoService.getIdEmpresaLogada());
		if (empresa == null) {
			throw new MsgApiException("Empresa do usuário logado não encontrada.");
		}
		return empresa;
	}

	public List<Empresa> getAllEmpresas() {
		return empresaRepository.findAll();
	}

	public Empresa getBuscarPorId(Long id) {
		return empresaRepository.buscarPorId(id);
	}

	public List<Empresa> getBuscaPorNome(String nome) {
		return empresaRepository.buscaPorNome(nome);
	}

	public boolean existeEmpresaPorNome(String nome) {
		return empresaRepository.existePorNome(nome);
	}

	public boolean existeEmpresaPorNomeDiferenteId(Long id, String nome) {
		return empresaRepository.existePorNomeDiferenteId(id, nome);
	}

	@Transactional
	public void deleteEmpresaById(Long id) {
		empresaRepository.deleteById(id);
	}

	public Empresa buscarEmpresaPorId(Long id) {
		return empresaRepository.buscarPorId(id);
	}

	private EmpresaDTO converterParaDto(Empresa empresa) {
		EmpresaDTO dto = new EmpresaDTO();
		dto.setId(empresa.getId());
		dto.setPessoaId(empresa.getPessoa().getId());
		dto.setNome(empresa.getPessoa().getNome());
		dto.setNomeFantasia(empresa.getPessoa().getNomeFantasia());
		dto.setCnpj(empresa.getPessoa().getCnpj());
		dto.setPlanoId(empresa.getPlano().getId());
		dto.setPlanoNome(empresa.getPlano().getNome());
		dto.setTipoPlano(empresa.getPlano().getTipoPlano());
		dto.setPlanoAtivo(empresa.getPlanoAtivo());
		dto.setBloqueio(empresa.getBloqueio());
		dto.setVigenciaPlano(empresa.getVigenciaPlano());
		dto.setLogoMarca(empresa.getLogoMarca());
		dto.setTotalUsuarios(empresa.getTotalUsuarios());
		dto.setTotalCliente(empresa.getTotalCliente());
		return dto;
	}

}
