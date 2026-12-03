package br.com.vanguarderp.service;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.vanguarderp.dto.ClienteFuncionarioDTO;
import br.com.vanguarderp.exceptions.MsgApiException;
import br.com.vanguarderp.model.ClienteFuncionario;
import br.com.vanguarderp.model.Pessoa;
import br.com.vanguarderp.repository.ClienteFuncionarioRepository;
import br.com.vanguarderp.repository.PessoaRepository;
import br.com.vanguarderp.util.PaginacaoUtil;

@Service
@Transactional(readOnly = true)
public class ClienteFuncionarioService {

	private static final Map<String, String> CAMPOS_ORDENACAO = Map.of(
			"id", "id",
			"tipo", "tipoClienteFuncionario",
			"pessoa", "pessoa.nome");

	private static final String CAMPOS_PERMITIDOS = "id, tipo ou pessoa";

	@Autowired
	private ClienteFuncionarioRepository clienteFuncionarioRepository;

	@Autowired
	private PessoaRepository pessoaRepository;

	@Autowired
	private UsuarioLogadoService usuarioLogadoService;

	@Transactional
	public ClienteFuncionarioDTO salvarClienteFuncionario(ClienteFuncionarioDTO dto) {
		Long idEmpresa = usuarioLogadoService.getIdEmpresaLogada();

		Pessoa pessoa = buscarPessoaDaEmpresa(dto.getPessoaId(), idEmpresa);

		if (clienteFuncionarioRepository.existePorPessoa(pessoa.getId(), null, idEmpresa)) {
			throw new MsgApiException("Esta pessoa já está cadastrada como cliente/funcionário.");
		}

		ClienteFuncionario clienteFuncionario = new ClienteFuncionario();
		clienteFuncionario.setTipoClienteFuncionario(dto.getTipoClienteFuncionario());
		clienteFuncionario.setPessoa(pessoa);
		clienteFuncionario.setEmpresa(usuarioLogadoService.getEmpresaLogada());

		return converterParaDto(clienteFuncionarioRepository.saveAndFlush(clienteFuncionario));
	}

	@Transactional
	public ClienteFuncionarioDTO atualizarClienteFuncionario(ClienteFuncionarioDTO dto) {
		if (dto.getId() == null) {
			throw new MsgApiException("Informe o id do cliente/funcionário que será atualizado.");
		}

		Long idEmpresa = usuarioLogadoService.getIdEmpresaLogada();

		ClienteFuncionario clienteFuncionario = clienteFuncionarioRepository.buscarPorId(dto.getId(), idEmpresa)
				.orElseThrow(() -> new MsgApiException("Cliente/funcionário não encontrado para a empresa logada."));

		Pessoa pessoa = buscarPessoaDaEmpresa(dto.getPessoaId(), idEmpresa);

		if (clienteFuncionarioRepository.existePorPessoa(pessoa.getId(), clienteFuncionario.getId(), idEmpresa)) {
			throw new MsgApiException("Esta pessoa já está vinculada a outro cliente/funcionário.");
		}

		clienteFuncionario.setTipoClienteFuncionario(dto.getTipoClienteFuncionario());
		clienteFuncionario.setPessoa(pessoa);

		return converterParaDto(clienteFuncionarioRepository.saveAndFlush(clienteFuncionario));
	}

	@Transactional
	public void deletarClienteFuncionario(Long id, Long idEmpresa) {
		ClienteFuncionario clienteFuncionario = clienteFuncionarioRepository.buscarPorId(id, idEmpresa)
				.orElseThrow(() -> new MsgApiException("Cliente/funcionário não encontrado para a empresa logada, portanto não pode ser deletado."));

		if (clienteFuncionario.getUsuario() != null) {
			throw new MsgApiException("Este cliente/funcionário possui usuário de acesso vinculado. Delete o usuário antes.");
		}

		clienteFuncionarioRepository.deleteById(id, idEmpresa);
	}

	private Pessoa buscarPessoaDaEmpresa(Long idPessoa, Long idEmpresa) {
		return pessoaRepository.buscarPorId(idPessoa, idEmpresa)
				.orElseThrow(() -> new MsgApiException("Pessoa não encontrada para a empresa logada."));
	}

	public List<ClienteFuncionarioDTO> listarClientesFuncionariosDto(Long empresaId) {
		return converterListaParaDto(clienteFuncionarioRepository.listar(empresaId));
	}

	public List<ClienteFuncionarioDTO> listarClientesFuncionariosPaginadoDto(Long empresaId, int page, int size, String sort, String direction) {
		Pageable pageable = PaginacaoUtil.criarPageable(page, size, sort, direction, CAMPOS_ORDENACAO, CAMPOS_PERMITIDOS);
		return converterListaParaDto(clienteFuncionarioRepository.listarPaginado(empresaId, pageable).getContent());
	}

	public ClienteFuncionarioDTO buscarClienteFuncionarioDtoPorId(Long id, Long empresaId) {
		return converterParaDto(clienteFuncionarioRepository.buscarPorId(id, empresaId)
				.orElseThrow(() -> new MsgApiException("Cliente/funcionário não encontrado para a empresa logada.")));
	}

	public List<ClienteFuncionarioDTO> buscarClientesFuncionariosDtoPorNome(String nome, Long idEmpresa) {
		return converterListaParaDto(clienteFuncionarioRepository.buscaPorNome(nome, idEmpresa));
	}

	public List<ClienteFuncionario> getAllClientesFuncionarios(Long idEmpresa) {
		return clienteFuncionarioRepository.findAll(idEmpresa);
	}

	public ClienteFuncionario findByPessoa(Long idPessoa, Long idEmpresa) {
		return clienteFuncionarioRepository.findByPessoa(idPessoa, idEmpresa);
	}

	public List<ClienteFuncionario> getBuscaPorNome(String nome, Long idEmpresa) {
		return clienteFuncionarioRepository.buscaPorNome(nome, idEmpresa);
	}

	public boolean existeClienteFuncionarioPorNome(String nome, Long idEmpresa) {
		return clienteFuncionarioRepository.existePorNome(nome, idEmpresa);
	}

	public boolean existeClienteFuncionarioPorNomeDiferenteId(Long id, String nome, Long idEmpresa) {
		return clienteFuncionarioRepository.existePorNomeDiferenteId(id, nome, idEmpresa);
	}

	@Transactional
	public ClienteFuncionario salvar(ClienteFuncionario clienteFuncionario) {
		return clienteFuncionarioRepository.saveAndFlush(clienteFuncionario);
	}

	@Transactional
	public void deleteClienteFuncionarioByIdAndEmpresa(Long id, Long idEmpresa) {
		clienteFuncionarioRepository.deleteById(id, idEmpresa);
	}

	public Page<ClienteFuncionario> listarClientesFuncionariosPaginado(Long empresaId, Pageable pageable) {
		return clienteFuncionarioRepository.listarPaginado(empresaId, pageable);
	}

	public long totalClientesFuncionarios(Long empresaId) {
		return clienteFuncionarioRepository.total(empresaId);
	}

	public Optional<ClienteFuncionario> buscarClienteFuncionarioPorId(Long id, Long empresaId) {
		return clienteFuncionarioRepository.buscarPorId(id, empresaId);
	}

	public List<ClienteFuncionario> buscarClientesFuncionariosPorIds(Iterable<Long> ids, Long empresaId) {
		return clienteFuncionarioRepository.buscarPorIds(ids, empresaId);
	}

	public boolean existeClienteFuncionarioPorId(Long id, Long empresaId) {
		return clienteFuncionarioRepository.existePorId(id, empresaId);
	}

	public List<ClienteFuncionario> listarClientesFuncionarios(Long empresaId) {
		return clienteFuncionarioRepository.listar(empresaId);
	}

	@Transactional
	public long deletarClientesFuncionariosPorIds(Iterable<Long> ids, Long empresaId) {
		return clienteFuncionarioRepository.deletarAllPorIds(ids, empresaId);
	}

	@Transactional
	public long deletarTodosClientesFuncionarios(Long empresaId) {
		return clienteFuncionarioRepository.deletarAll(empresaId);
	}

	@Transactional
	public void removeUsuarioClienteFuncionario(Long id, Long idEmpresa) {
		clienteFuncionarioRepository.removeUsuarioClienteFuncionario(id, idEmpresa);
	}

	private ClienteFuncionarioDTO converterParaDto(ClienteFuncionario clienteFuncionario) {
		ClienteFuncionarioDTO dto = new ClienteFuncionarioDTO();
		dto.setId(clienteFuncionario.getId());
		dto.setTipoClienteFuncionario(clienteFuncionario.getTipoClienteFuncionario());
		dto.setPessoaId(clienteFuncionario.getPessoa().getId());
		dto.setPessoaNome(clienteFuncionario.getPessoa().getNome());
		dto.setUsuarioId(clienteFuncionario.getUsuario() != null ? clienteFuncionario.getUsuario().getId() : null);
		dto.setEmpresaId(clienteFuncionario.getEmpresa().getId());
		return dto;
	}

	private List<ClienteFuncionarioDTO> converterListaParaDto(List<ClienteFuncionario> lista) {
		return lista.stream().map(this::converterParaDto).toList();
	}

}
