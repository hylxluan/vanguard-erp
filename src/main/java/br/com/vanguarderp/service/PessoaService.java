package br.com.vanguarderp.service;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.vanguarderp.dto.PessoaDTO;
import br.com.vanguarderp.enums.TipoPessoa;
import br.com.vanguarderp.exceptions.MsgApiException;
import br.com.vanguarderp.model.Pessoa;
import br.com.vanguarderp.repository.ClienteFuncionarioRepository;
import br.com.vanguarderp.repository.EmpresaRepository;
import br.com.vanguarderp.repository.PessoaRepository;
import br.com.vanguarderp.util.PaginacaoUtil;
import br.com.vanguarderp.util.TextoUtil;

@Service
@Transactional(readOnly = true)
public class PessoaService {

	private static final Map<String, String> CAMPOS_ORDENACAO = Map.of(
			"id", "id",
			"nome", "nome",
			"cpf", "cpf",
			"email", "email",
			"tipoPessoa", "tipoPessoa",
			"dataCadastro", "dataCadastro");

	private static final String CAMPOS_PERMITIDOS = "id, nome, cpf, email, tipoPessoa ou dataCadastro";

	@Autowired
	private PessoaRepository pessoaRepository;

	@Autowired
	private ClienteFuncionarioRepository clienteFuncionarioRepository;

	@Autowired
	private EmpresaRepository empresaRepository;

	@Autowired
	private UsuarioLogadoService usuarioLogadoService;

	@Transactional
	public PessoaDTO salvarPessoa(PessoaDTO dto) {
		Pessoa pessoa = new Pessoa();
		pessoa.setEmpresa(usuarioLogadoService.getEmpresaLogada());

		preencherEValidar(pessoa, dto, null);

		return converterParaDto(pessoaRepository.saveAndFlush(pessoa));
	}

	@Transactional
	public PessoaDTO atualizarPessoa(PessoaDTO dto) {
		if (dto.getId() == null) {
			throw new MsgApiException("Informe o id da pessoa que será atualizada.");
		}

		Pessoa pessoa = pessoaRepository.buscarPorId(dto.getId(), usuarioLogadoService.getIdEmpresaLogada())
				.orElseThrow(() -> new MsgApiException("Pessoa não encontrada para a empresa logada."));

		preencherEValidar(pessoa, dto, pessoa.getId());

		return converterParaDto(pessoaRepository.saveAndFlush(pessoa));
	}

	private void preencherEValidar(Pessoa pessoa, PessoaDTO dto, Long idAtual) {
		String cpf = TextoUtil.trim(dto.getCpf());
		String cnpj = TextoUtil.textoOuNull(dto.getCnpj());
		String inscricaoEstadual = TextoUtil.textoOuNull(dto.getInscricaoEstadual());
		String email = TextoUtil.trim(dto.getEmail());

		if (dto.getTipoPessoa() == TipoPessoa.PJ) {
			if (cnpj == null) {
				throw new MsgApiException("CNPJ deve ser informado para pessoa jurídica.");
			}
			if (TextoUtil.textoOuNull(dto.getRazaoSocial()) == null) {
				throw new MsgApiException("Razão social deve ser informada para pessoa jurídica.");
			}
		}

		if (pessoaRepository.existePorCpf(cpf, idAtual)) {
			throw new MsgApiException("Já existe uma pessoa cadastrada com este CPF.");
		}

		if (pessoaRepository.existePorEmail(email, idAtual)) {
			throw new MsgApiException("Já existe uma pessoa cadastrada com este e-mail.");
		}

		if (cnpj != null && pessoaRepository.existePorCnpj(cnpj, idAtual)) {
			throw new MsgApiException("Já existe uma pessoa cadastrada com este CNPJ.");
		}

		if (inscricaoEstadual != null && pessoaRepository.existePorInscricaoEstadual(inscricaoEstadual, idAtual)) {
			throw new MsgApiException("Já existe uma pessoa cadastrada com esta inscrição estadual.");
		}

		pessoa.setNome(TextoUtil.trim(dto.getNome()));
		pessoa.setRazaoSocial(TextoUtil.textoOuNull(dto.getRazaoSocial()));
		pessoa.setNomeFantasia(TextoUtil.textoOuNull(dto.getNomeFantasia()));
		pessoa.setInscricaoEstadual(inscricaoEstadual);
		pessoa.setCnpj(cnpj);
		pessoa.setTelefone(TextoUtil.trim(dto.getTelefone()));
		pessoa.setCpf(cpf);
		pessoa.setEmail(email);
		pessoa.setTipoPessoa(dto.getTipoPessoa());
		pessoa.setAtivo(dto.getAtivo() == null ? Boolean.TRUE : dto.getAtivo());
		pessoa.setObservacao(dto.getObservacao());
		pessoa.setCep(TextoUtil.trim(dto.getCep()));
		pessoa.setLogradouro(TextoUtil.trim(dto.getLogradouro()));
		pessoa.setBairro(TextoUtil.trim(dto.getBairro()));
		pessoa.setEstado(TextoUtil.trim(dto.getEstado()));
		pessoa.setCidade(TextoUtil.trim(dto.getCidade()));
		pessoa.setPais(TextoUtil.trim(dto.getPais()));
		pessoa.setComplemento(TextoUtil.textoOuNull(dto.getComplemento()));
	}

	@Transactional
	public void deletePessoaByIdAndEmpresa(Long id, Long idEmpresa) {
		if (!pessoaRepository.existePorId(id, idEmpresa)) {
			throw new MsgApiException("Pessoa não encontrada para a empresa logada, portanto não pode ser deletada.");
		}

		if (empresaRepository.existeEmpresaComPessoa(id)) {
			throw new MsgApiException("Esta pessoa é o cadastro da própria empresa e não pode ser deletada.");
		}

		if (clienteFuncionarioRepository.existePorPessoa(id, null, idEmpresa)) {
			throw new MsgApiException("Esta pessoa está vinculada a um cliente/funcionário. Remova o vínculo antes de deletar.");
		}

		pessoaRepository.deleteById(id, idEmpresa);
	}

	public List<PessoaDTO> listarPessoasDto(Long empresaId) {
		return converterListaParaDto(pessoaRepository.listar(empresaId));
	}

	public List<PessoaDTO> listarPessoasPaginadoDto(Long empresaId, int page, int size, String sort, String direction) {
		Pageable pageable = PaginacaoUtil.criarPageable(page, size, sort, direction, CAMPOS_ORDENACAO, CAMPOS_PERMITIDOS);
		return converterListaParaDto(pessoaRepository.listarPaginado(empresaId, pageable).getContent());
	}

	public PessoaDTO buscarPessoaDtoPorId(Long id, Long empresaId) {
		return converterParaDto(pessoaRepository.buscarPorId(id, empresaId)
				.orElseThrow(() -> new MsgApiException("Pessoa não encontrada para a empresa logada.")));
	}

	public List<PessoaDTO> buscarPessoasDtoPorNome(String nome, Long idEmpresa) {
		return converterListaParaDto(pessoaRepository.buscaPorNome(nome, idEmpresa));
	}

	public List<Pessoa> getAllPessoas(Long idEmpresa) {
		return pessoaRepository.findAll(idEmpresa);
	}

	public List<Pessoa> getBuscaPorNome(String nome, Long idEmpresa) {
		return pessoaRepository.buscaPorNome(nome, idEmpresa);
	}

	public boolean existePessoaPorNome(String nome, Long idEmpresa) {
		return pessoaRepository.existePorNome(nome, idEmpresa);
	}

	public boolean existePessoaPorNomeDiferenteId(Long id, String nome, Long idEmpresa) {
		return pessoaRepository.existePorNomeDiferenteId(id, nome, idEmpresa);
	}

	public Page<Pessoa> listarPessoasPaginado(Long empresaId, Pageable pageable) {
		return pessoaRepository.listarPaginado(empresaId, pageable);
	}

	public long totalPessoas(Long empresaId) {
		return pessoaRepository.total(empresaId);
	}

	public Optional<Pessoa> buscarPessoaPorId(Long id, Long empresaId) {
		return pessoaRepository.buscarPorId(id, empresaId);
	}

	public List<Pessoa> buscarPessoasPorIds(Iterable<Long> ids, Long empresaId) {
		return pessoaRepository.buscarPorIds(ids, empresaId);
	}

	public boolean existePessoaPorId(Long id, Long empresaId) {
		return pessoaRepository.existePorId(id, empresaId);
	}

	public List<Pessoa> listarPessoas(Long empresaId) {
		return pessoaRepository.listar(empresaId);
	}

	@Transactional
	public long deletarPessoasPorIds(Iterable<Long> ids, Long empresaId) {
		return pessoaRepository.deletarAllPorIds(ids, empresaId);
	}

	@Transactional
	public long deletarTodasPessoas(Long empresaId) {
		return pessoaRepository.deletarAll(empresaId);
	}

	private PessoaDTO converterParaDto(Pessoa pessoa) {
		PessoaDTO dto = new PessoaDTO();
		dto.setId(pessoa.getId());
		dto.setNome(pessoa.getNome());
		dto.setRazaoSocial(pessoa.getRazaoSocial());
		dto.setNomeFantasia(pessoa.getNomeFantasia());
		dto.setInscricaoEstadual(pessoa.getInscricaoEstadual());
		dto.setCnpj(pessoa.getCnpj());
		dto.setTelefone(pessoa.getTelefone());
		dto.setCpf(pessoa.getCpf());
		dto.setEmail(pessoa.getEmail());
		dto.setTipoPessoa(pessoa.getTipoPessoa());
		dto.setAtivo(pessoa.getAtivo());
		dto.setDataCadastro(pessoa.getDataCadastro());
		dto.setObservacao(pessoa.getObservacao());
		dto.setCep(pessoa.getCep());
		dto.setLogradouro(pessoa.getLogradouro());
		dto.setBairro(pessoa.getBairro());
		dto.setEstado(pessoa.getEstado());
		dto.setCidade(pessoa.getCidade());
		dto.setPais(pessoa.getPais());
		dto.setComplemento(pessoa.getComplemento());
		dto.setEmpresaId(pessoa.getEmpresa().getId());
		return dto;
	}

	private List<PessoaDTO> converterListaParaDto(List<Pessoa> pessoas) {
		return pessoas.stream().map(this::converterParaDto).toList();
	}

}
