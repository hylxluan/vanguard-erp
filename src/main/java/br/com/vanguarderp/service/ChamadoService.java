package br.com.vanguarderp.service;

import java.time.LocalDate;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.vanguarderp.dto.ChamadoDTO;
import br.com.vanguarderp.enums.StatusChamado;
import br.com.vanguarderp.exceptions.MsgApiException;
import br.com.vanguarderp.model.Chamado;
import br.com.vanguarderp.model.Usuario;
import br.com.vanguarderp.repository.ChamadoRepository;
import br.com.vanguarderp.repository.MensagemRepository;
import br.com.vanguarderp.repository.UsuarioRepository;
import br.com.vanguarderp.util.PaginacaoUtil;
import br.com.vanguarderp.util.TextoUtil;
import br.com.vanguarderp.util.UsuarioUtil;

@Service
@Transactional(readOnly = true)
public class ChamadoService {

	/* Ao entrar num desses status o chamado registra data e usuário de fechamento */
	private static final Set<StatusChamado> STATUS_FECHAMENTO = EnumSet.of(StatusChamado.RESOLVIDO, StatusChamado.FECHADO, StatusChamado.CANCELADO);

	/* Chamado fechado ou cancelado não aceita alteração nem mensagens novas */
	public static final Set<StatusChamado> STATUS_ENCERRADOS = EnumSet.of(StatusChamado.FECHADO, StatusChamado.CANCELADO);

	private static final Map<String, String> CAMPOS_ORDENACAO = Map.of(
			"id", "id",
			"titulo", "titulo",
			"status", "status",
			"prioridade", "prioridade",
			"dataAbertura", "dataAbertura");

	private static final String CAMPOS_PERMITIDOS = "id, titulo, status, prioridade ou dataAbertura";

	@Autowired
	private ChamadoRepository chamadoRepository;

	@Autowired
	private MensagemRepository mensagemRepository;

	@Autowired
	private UsuarioRepository usuarioRepository;

	@Autowired
	private UsuarioLogadoService usuarioLogadoService;

	@Transactional
	public ChamadoDTO salvarChamado(ChamadoDTO dto) {
		Long idEmpresa = usuarioLogadoService.getIdEmpresaLogada();

		Chamado chamado = new Chamado();
		chamado.setEmpresa(usuarioLogadoService.getEmpresaLogada());
		chamado.setStatus(StatusChamado.ABERTO);
		chamado.setDataAbertura(LocalDate.now());
		chamado.setUsuarioAbertura(buscarUsuario(usuarioLogadoService.getIdUsuarioLogado(), idEmpresa, "Usuário logado"));

		preencher(chamado, dto, idEmpresa);

		return converterParaDto(chamadoRepository.saveAndFlush(chamado));
	}

	@Transactional
	public ChamadoDTO atualizarChamado(ChamadoDTO dto) {
		if (dto.getId() == null) {
			throw new MsgApiException("Informe o id do chamado que será atualizado.");
		}

		Long idEmpresa = usuarioLogadoService.getIdEmpresaLogada();

		Chamado chamado = chamadoRepository.buscarPorId(dto.getId(), idEmpresa)
				.orElseThrow(() -> new MsgApiException("Chamado não encontrado para a empresa logada."));

		if (STATUS_ENCERRADOS.contains(chamado.getStatus())) {
			throw new MsgApiException("Chamado fechado ou cancelado não pode ser alterado.");
		}

		preencher(chamado, dto, idEmpresa);

		StatusChamado novoStatus = dto.getStatus() != null ? dto.getStatus() : chamado.getStatus();

		if (STATUS_FECHAMENTO.contains(novoStatus) && !STATUS_FECHAMENTO.contains(chamado.getStatus())) {
			chamado.setDataFechamento(LocalDate.now());
			chamado.setUsuarioFechamento(buscarUsuario(usuarioLogadoService.getIdUsuarioLogado(), idEmpresa, "Usuário logado"));
		} else if (!STATUS_FECHAMENTO.contains(novoStatus)) {
			/* Chamado resolvido que voltou para atendimento: limpa o fechamento */
			chamado.setDataFechamento(null);
			chamado.setUsuarioFechamento(null);
		}

		chamado.setStatus(novoStatus);

		return converterParaDto(chamadoRepository.saveAndFlush(chamado));
	}

	private void preencher(Chamado chamado, ChamadoDTO dto, Long idEmpresa) {
		chamado.setTitulo(TextoUtil.trim(dto.getTitulo()));
		chamado.setDescricao(dto.getDescricao());
		chamado.setTipoChamado(dto.getTipoChamado());
		chamado.setPrioridade(dto.getPrioridade());
		chamado.setAtendente(buscarUsuario(dto.getAtendenteId(), idEmpresa, "Atendente"));
		chamado.setCliente(buscarUsuario(dto.getClienteId(), idEmpresa, "Cliente"));
	}

	private Usuario buscarUsuario(Long idUsuario, Long idEmpresa, String papel) {
		return usuarioRepository.buscarPorId(idUsuario, idEmpresa)
				.orElseThrow(() -> new MsgApiException(papel + " não encontrado para a empresa logada."));
	}

	@Transactional
	public void deleteChamadoByIdAndEmpresa(Long id, Long idEmpresa) {
		if (!chamadoRepository.existePorId(id, idEmpresa)) {
			throw new MsgApiException("Chamado não encontrado para a empresa logada, portanto não pode ser deletado.");
		}

		mensagemRepository.deleteAllByChamado(id, idEmpresa);
		chamadoRepository.deleteById(id, idEmpresa);
	}

	public List<ChamadoDTO> listarChamadosDto(Long empresaId) {
		return converterListaParaDto(chamadoRepository.listar(empresaId));
	}

	public List<ChamadoDTO> listarChamadosPaginadoDto(Long empresaId, int page, int size, String sort, String direction) {
		Pageable pageable = PaginacaoUtil.criarPageable(page, size, sort, direction, CAMPOS_ORDENACAO, CAMPOS_PERMITIDOS);
		return converterListaParaDto(chamadoRepository.listarPaginado(empresaId, pageable).getContent());
	}

	public ChamadoDTO buscarChamadoDtoPorId(Long id, Long empresaId) {
		return converterParaDto(chamadoRepository.buscarPorId(id, empresaId)
				.orElseThrow(() -> new MsgApiException("Chamado não encontrado para a empresa logada.")));
	}

	public List<ChamadoDTO> buscarChamadosDtoPorTitulo(String titulo, Long idEmpresa) {
		return converterListaParaDto(chamadoRepository.buscaPorTitulo(titulo, idEmpresa));
	}

	public List<Chamado> getAllChamados(Long idEmpresa) {
		return chamadoRepository.findAll(idEmpresa);
	}

	public List<Chamado> getBuscaPorTitulo(String titulo, Long idEmpresa) {
		return chamadoRepository.buscaPorTitulo(titulo, idEmpresa);
	}

	public boolean existeChamadoPorTitulo(String titulo, Long idEmpresa) {
		return chamadoRepository.existePorTitulo(titulo, idEmpresa);
	}

	public boolean existeChamadoPorTituloDiferenteId(Long id, String titulo, Long idEmpresa) {
		return chamadoRepository.existePorTituloDiferenteId(id, titulo, idEmpresa);
	}

	public Page<Chamado> listarChamadosPaginado(Long empresaId, Pageable pageable) {
		return chamadoRepository.listarPaginado(empresaId, pageable);
	}

	public long totalChamados(Long empresaId) {
		return chamadoRepository.total(empresaId);
	}

	public Optional<Chamado> buscarChamadoPorId(Long id, Long empresaId) {
		return chamadoRepository.buscarPorId(id, empresaId);
	}

	public List<Chamado> buscarChamadosPorIds(Iterable<Long> ids, Long empresaId) {
		return chamadoRepository.buscarPorIds(ids, empresaId);
	}

	public boolean existeChamadoPorId(Long id, Long empresaId) {
		return chamadoRepository.existePorId(id, empresaId);
	}

	public List<Chamado> listarChamados(Long empresaId) {
		return chamadoRepository.listar(empresaId);
	}

	@Transactional
	public long deletarChamadosPorIds(Iterable<Long> ids, Long empresaId) {
		return chamadoRepository.deletarAllPorIds(ids, empresaId);
	}

	@Transactional
	public long deletarTodosChamados(Long empresaId) {
		return chamadoRepository.deletarAll(empresaId);
	}

	private ChamadoDTO converterParaDto(Chamado chamado) {
		ChamadoDTO dto = new ChamadoDTO();
		dto.setId(chamado.getId());
		dto.setTitulo(chamado.getTitulo());
		dto.setDescricao(chamado.getDescricao());
		dto.setTipoChamado(chamado.getTipoChamado());
		dto.setStatus(chamado.getStatus());
		dto.setPrioridade(chamado.getPrioridade());
		dto.setDataAbertura(chamado.getDataAbertura());
		dto.setDataFechamento(chamado.getDataFechamento());
		dto.setAtendenteId(chamado.getAtendente().getId());
		dto.setAtendenteNome(UsuarioUtil.nomeUsuario(chamado.getAtendente()));
		dto.setClienteId(chamado.getCliente().getId());
		dto.setClienteNome(UsuarioUtil.nomeUsuario(chamado.getCliente()));
		dto.setUsuarioAberturaId(chamado.getUsuarioAbertura().getId());
		dto.setUsuarioFechamentoId(chamado.getUsuarioFechamento() != null ? chamado.getUsuarioFechamento().getId() : null);
		dto.setEmpresaId(chamado.getEmpresa().getId());
		return dto;
	}

	private List<ChamadoDTO> converterListaParaDto(List<Chamado> chamados) {
		return chamados.stream().map(this::converterParaDto).toList();
	}

}
