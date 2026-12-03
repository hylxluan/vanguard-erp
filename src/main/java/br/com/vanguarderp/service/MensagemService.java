package br.com.vanguarderp.service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.vanguarderp.dto.MensagemDTO;
import br.com.vanguarderp.exceptions.MsgApiException;
import br.com.vanguarderp.model.Chamado;
import br.com.vanguarderp.model.Mensagem;
import br.com.vanguarderp.repository.ChamadoRepository;
import br.com.vanguarderp.repository.MensagemRepository;

@Service
@Transactional(readOnly = true)
public class MensagemService {

	@Autowired
	private MensagemRepository mensagemRepository;

	@Autowired
	private ChamadoRepository chamadoRepository;

	@Autowired
	private UsuarioLogadoService usuarioLogadoService;

	/* Atendente e cliente da mensagem vêm sempre do chamado, para não haver mensagem "cruzada" entre chamados */
	@Transactional
	public MensagemDTO salvarMensagem(MensagemDTO dto) {
		Long idEmpresa = usuarioLogadoService.getIdEmpresaLogada();

		Chamado chamado = buscarChamadoAberto(dto.getChamadoId(), idEmpresa);

		Mensagem mensagem = new Mensagem();
		mensagem.setEmpresa(usuarioLogadoService.getEmpresaLogada());
		mensagem.setChamado(chamado);
		mensagem.setAtendente(chamado.getAtendente());
		mensagem.setCliente(chamado.getCliente());
		mensagem.setConteudo(dto.getConteudo().trim());
		mensagem.setArquivo(dto.getArquivo());
		mensagem.setDataEnvio(LocalDateTime.now());
		mensagem.setLida(Boolean.FALSE);

		return converterParaDto(mensagemRepository.saveAndFlush(mensagem));
	}

	@Transactional
	public MensagemDTO atualizarMensagem(MensagemDTO dto) {
		if (dto.getId() == null) {
			throw new MsgApiException("Informe o id da mensagem que será atualizada.");
		}

		Long idEmpresa = usuarioLogadoService.getIdEmpresaLogada();

		Mensagem mensagem = mensagemRepository.buscarPorId(dto.getId(), idEmpresa)
				.orElseThrow(() -> new MsgApiException("Mensagem não encontrada para a empresa logada."));

		if (!mensagem.getChamado().getId().equals(dto.getChamadoId())) {
			throw new MsgApiException("A mensagem informada não pertence a este chamado.");
		}

		validarChamadoAberto(mensagem.getChamado());

		mensagem.setConteudo(dto.getConteudo().trim());
		mensagem.setArquivo(dto.getArquivo());

		return converterParaDto(mensagemRepository.saveAndFlush(mensagem));
	}

	@Transactional
	public void marcarComoLida(Long id, Long idEmpresa) {
		if (!mensagemRepository.existePorId(id, idEmpresa)) {
			throw new MsgApiException("Mensagem não encontrada para a empresa logada.");
		}
		mensagemRepository.updateLida(id, Boolean.TRUE, idEmpresa);
	}

	@Transactional
	public void deletarMensagem(Long id, Long idEmpresa) {
		if (!mensagemRepository.existePorId(id, idEmpresa)) {
			throw new MsgApiException("Mensagem não encontrada para a empresa logada, portanto não pode ser deletada.");
		}
		mensagemRepository.deleteById(id, idEmpresa);
	}

	public List<MensagemDTO> listarMensagensDoChamadoDto(Long idChamado, Long idEmpresa) {
		validarChamadoExiste(idChamado, idEmpresa);
		return converterListaParaDto(mensagemRepository.findAllByChamado(idChamado, idEmpresa));
	}

	public List<MensagemDTO> listarNaoLidasDoChamadoDto(Long idChamado, Long idEmpresa) {
		validarChamadoExiste(idChamado, idEmpresa);
		return converterListaParaDto(mensagemRepository.findAllNaoLidasByChamado(idChamado, idEmpresa));
	}

	public MensagemDTO buscarMensagemDtoPorId(Long id, Long idEmpresa) {
		return converterParaDto(mensagemRepository.buscarPorId(id, idEmpresa)
				.orElseThrow(() -> new MsgApiException("Mensagem não encontrada para a empresa logada.")));
	}

	private void validarChamadoExiste(Long idChamado, Long idEmpresa) {
		if (!chamadoRepository.existePorId(idChamado, idEmpresa)) {
			throw new MsgApiException("Chamado não encontrado para a empresa logada.");
		}
	}

	private Chamado buscarChamadoAberto(Long idChamado, Long idEmpresa) {
		Chamado chamado = chamadoRepository.buscarPorId(idChamado, idEmpresa)
				.orElseThrow(() -> new MsgApiException("Chamado não encontrado para a empresa logada."));
		validarChamadoAberto(chamado);
		return chamado;
	}

	private void validarChamadoAberto(Chamado chamado) {
		if (ChamadoService.STATUS_ENCERRADOS.contains(chamado.getStatus())) {
			throw new MsgApiException("Chamado fechado ou cancelado não aceita mensagens.");
		}
	}

	public List<Mensagem> getAllMensagens(Long idEmpresa) {
		return mensagemRepository.findAll(idEmpresa);
	}

	public List<Mensagem> getBuscaPorConteudo(String conteudo, Long idEmpresa) {
		return mensagemRepository.buscaPorConteudo(conteudo, idEmpresa);
	}

	public boolean existeMensagemPorConteudo(String conteudo, Long idEmpresa) {
		return mensagemRepository.existePorConteudo(conteudo, idEmpresa);
	}

	public boolean existeMensagemPorConteudoDiferenteId(Long id, String conteudo, Long idEmpresa) {
		return mensagemRepository.existePorConteudoDiferenteId(id, conteudo, idEmpresa);
	}

	@Transactional
	public void deleteMensagemByIdAndEmpresa(Long id, Long idEmpresa) {
		mensagemRepository.deleteById(id, idEmpresa);
	}

	// ====================Métodos específicos para Chamado====================

	public List<Mensagem> getFindAllByChamado(Long idChamado, Long idEmpresa) {
		return mensagemRepository.findAllByChamado(idChamado, idEmpresa);
	}

	public List<Mensagem> getBuscaPorConteudoByChamado(String conteudo, Long idChamado, Long idEmpresa) {
		return mensagemRepository.buscaPorConteudoByChamado(conteudo, idChamado, idEmpresa);
	}

	public boolean existeMensagemPorConteudoByChamado(String conteudo, Long idChamado, Long idEmpresa) {
		return mensagemRepository.existePorConteudoByChamado(conteudo, idChamado, idEmpresa);
	}

	public boolean existeMensagemPorConteudoDiferenteIdByChamado(Long id, String conteudo, Long idChamado, Long idEmpresa) {
		return mensagemRepository.existePorConteudoDiferenteIdByChamado(id, conteudo, idChamado, idEmpresa);
	}

	public long countByChamado(Long idChamado, Long idEmpresa) {
		return mensagemRepository.countByChamado(idChamado, idEmpresa);
	}

	@Transactional
	public void deleteAllMensagensByChamado(Long idChamado, Long idEmpresa) {
		mensagemRepository.deleteAllByChamado(idChamado, idEmpresa);
	}

	@Transactional
	public void deleteMensagemByIdAndChamado(Long id, Long idChamado, Long idEmpresa) {
		mensagemRepository.deleteByIdAndChamado(id, idChamado, idEmpresa);
	}

	// ====================Métodos para Status de Leitura====================

	public List<Mensagem> getFindAllNaoLidas(Long idEmpresa) {
		return mensagemRepository.findAllNaoLidas(idEmpresa);
	}

	public List<Mensagem> getFindAllNaoLidasByChamado(Long idChamado, Long idEmpresa) {
		return mensagemRepository.findAllNaoLidasByChamado(idChamado, idEmpresa);
	}

	public long countNaoLidasByChamado(Long idChamado, Long idEmpresa) {
		return mensagemRepository.countNaoLidasByChamado(idChamado, idEmpresa);
	}

	@Transactional
	public void updateLida(Long id, Boolean lida, Long idEmpresa) {
		mensagemRepository.updateLida(id, lida, idEmpresa);
	}

	// ====================Métodos para Atendente====================

	public List<Mensagem> getFindAllByAtendente(Long idAtendente, Long idEmpresa) {
		return mensagemRepository.findAllByAtendente(idAtendente, idEmpresa);
	}

	public long countByAtendente(Long idAtendente, Long idEmpresa) {
		return mensagemRepository.countByAtendente(idAtendente, idEmpresa);
	}

	// ====================Métodos para Cliente====================

	public List<Mensagem> getFindAllByCliente(Long idCliente, Long idEmpresa) {
		return mensagemRepository.findAllByCliente(idCliente, idEmpresa);
	}

	public long countByCliente(Long idCliente, Long idEmpresa) {
		return mensagemRepository.countByCliente(idCliente, idEmpresa);
	}

	// ====================Métodos Combinados====================

	public List<Mensagem> getFindAllByChamadoAndAtendente(Long idChamado, Long idAtendente, Long idEmpresa) {
		return mensagemRepository.findAllByChamadoAndAtendente(idChamado, idAtendente, idEmpresa);
	}

	public List<Mensagem> getFindAllNaoLidasByAtendente(Long idAtendente, Long idEmpresa) {
		return mensagemRepository.findAllNaoLidasByAtendente(idAtendente, idEmpresa);
	}

	public List<Mensagem> getFindAllNaoLidasByCliente(Long idCliente, Long idEmpresa) {
		return mensagemRepository.findAllNaoLidasByCliente(idCliente, idEmpresa);
	}

	// ====================Métodos genéricos do JpaVanguardRepository====================

	public Page<Mensagem> listarMensagensPaginado(Long empresaId, Pageable pageable) {
		return mensagemRepository.listarPaginado(empresaId, pageable);
	}

	public long totalMensagens(Long empresaId) {
		return mensagemRepository.total(empresaId);
	}

	public Optional<Mensagem> buscarMensagemPorId(Long id, Long empresaId) {
		return mensagemRepository.buscarPorId(id, empresaId);
	}

	public List<Mensagem> buscarMensagensPorIds(Iterable<Long> ids, Long empresaId) {
		return mensagemRepository.buscarPorIds(ids, empresaId);
	}

	public boolean existeMensagemPorId(Long id, Long empresaId) {
		return mensagemRepository.existePorId(id, empresaId);
	}

	public List<Mensagem> listarMensagens(Long empresaId) {
		return mensagemRepository.listar(empresaId);
	}

	@Transactional
	public long deletarMensagensPorIds(Iterable<Long> ids, Long empresaId) {
		return mensagemRepository.deletarAllPorIds(ids, empresaId);
	}

	@Transactional
	public long deletarTodasMensagens(Long empresaId) {
		return mensagemRepository.deletarAll(empresaId);
	}

	private MensagemDTO converterParaDto(Mensagem mensagem) {
		MensagemDTO dto = new MensagemDTO();
		dto.setId(mensagem.getId());
		dto.setChamadoId(mensagem.getChamado().getId());
		dto.setConteudo(mensagem.getConteudo());
		dto.setArquivo(mensagem.getArquivo());
		dto.setLida(mensagem.getLida());
		dto.setDataEnvio(mensagem.getDataEnvio());
		dto.setAtendenteId(mensagem.getAtendente().getId());
		dto.setClienteId(mensagem.getCliente().getId());
		dto.setEmpresaId(mensagem.getEmpresa().getId());
		return dto;
	}

	private List<MensagemDTO> converterListaParaDto(List<Mensagem> mensagens) {
		return mensagens.stream().map(this::converterParaDto).toList();
	}

}
