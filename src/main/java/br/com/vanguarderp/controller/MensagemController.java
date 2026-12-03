package br.com.vanguarderp.controller;

import br.com.vanguarderp.dto.MensagemDTO;
import br.com.vanguarderp.service.MensagemService;
import br.com.vanguarderp.service.UsuarioLogadoService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/mensagem")
public class MensagemController {

	@Autowired
	private MensagemService mensagemService;

	@Autowired
	private UsuarioLogadoService usuarioLogadoService;

	@PostMapping("/cadastrar")
	public ResponseEntity<MensagemDTO> cadastrar(@RequestBody @Valid MensagemDTO dto) {
		return ResponseEntity.ok(mensagemService.salvarMensagem(dto));
	}

	@PostMapping("/atualizar")
	public ResponseEntity<MensagemDTO> atualizar(@RequestBody @Valid MensagemDTO dto) {
		return ResponseEntity.ok(mensagemService.atualizarMensagem(dto));
	}

	@GetMapping("/buscarPorId/{id}")
	public ResponseEntity<MensagemDTO> buscarPorId(@PathVariable(required = true) Long id) {
		return ResponseEntity.ok(mensagemService.buscarMensagemDtoPorId(id, usuarioLogadoService.getIdEmpresaLogada()));
	}

	@PreAuthorize("hasAuthority('ROLE_ADMIN')")
	@DeleteMapping("/deletarPorId/{id}")
	public ResponseEntity<String> deletarPorId(@PathVariable(required = true) Long id) {
		mensagemService.deletarMensagem(id, usuarioLogadoService.getIdEmpresaLogada());
		return ResponseEntity.ok("Mensagem deletada com sucesso!");
	}

	@GetMapping("/listarPorChamado/{chamadoId}")
	public ResponseEntity<List<MensagemDTO>> listarPorChamado(@PathVariable(required = true) Long chamadoId) {
		return ResponseEntity.ok(mensagemService.listarMensagensDoChamadoDto(chamadoId, usuarioLogadoService.getIdEmpresaLogada()));
	}

	@GetMapping("/naoLidasPorChamado/{chamadoId}")
	public ResponseEntity<List<MensagemDTO>> naoLidasPorChamado(@PathVariable(required = true) Long chamadoId) {
		return ResponseEntity.ok(mensagemService.listarNaoLidasDoChamadoDto(chamadoId, usuarioLogadoService.getIdEmpresaLogada()));
	}

	@PostMapping("/marcarLida/{id}")
	public ResponseEntity<String> marcarLida(@PathVariable(required = true) Long id) {
		mensagemService.marcarComoLida(id, usuarioLogadoService.getIdEmpresaLogada());
		return ResponseEntity.ok("Mensagem marcada como lida!");
	}

}
