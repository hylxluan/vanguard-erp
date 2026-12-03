package br.com.vanguarderp.controller;

import br.com.vanguarderp.dto.ChamadoDTO;
import br.com.vanguarderp.service.ChamadoService;
import br.com.vanguarderp.service.UsuarioLogadoService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/chamado")
public class ChamadoController {

	@Autowired
	private ChamadoService chamadoService;

	@Autowired
	private UsuarioLogadoService usuarioLogadoService;

	@PostMapping("/cadastrar")
	public ResponseEntity<ChamadoDTO> cadastrar(@RequestBody @Valid ChamadoDTO dto) {
		return ResponseEntity.ok(chamadoService.salvarChamado(dto));
	}

	@PostMapping("/atualizar")
	public ResponseEntity<ChamadoDTO> atualizar(@RequestBody @Valid ChamadoDTO dto) {
		return ResponseEntity.ok(chamadoService.atualizarChamado(dto));
	}

	@GetMapping("/listar")
	public ResponseEntity<List<ChamadoDTO>> listar() {
		return ResponseEntity.ok(chamadoService.listarChamadosDto(usuarioLogadoService.getIdEmpresaLogada()));
	}

	@GetMapping("/paginado")
	public ResponseEntity<List<ChamadoDTO>> listarPaginado(@RequestParam(defaultValue = "0") int page,
													  @RequestParam(defaultValue = "10") int size,
													  @RequestParam(defaultValue = "id") String sort,
													  @RequestParam(defaultValue = "desc") String direction) {
		return ResponseEntity.ok(chamadoService.listarChamadosPaginadoDto(usuarioLogadoService.getIdEmpresaLogada(), page, size, sort, direction));
	}

	@GetMapping("/buscarPorId/{id}")
	public ResponseEntity<ChamadoDTO> buscarPorId(@PathVariable(required = true) Long id) {
		return ResponseEntity.ok(chamadoService.buscarChamadoDtoPorId(id, usuarioLogadoService.getIdEmpresaLogada()));
	}

	@GetMapping("/buscarPorTitulo")
	public ResponseEntity<List<ChamadoDTO>> buscarPorTitulo(@RequestParam String titulo) {
		return ResponseEntity.ok(chamadoService.buscarChamadosDtoPorTitulo(titulo, usuarioLogadoService.getIdEmpresaLogada()));
	}

	@GetMapping("/total")
	public ResponseEntity<Long> total() {
		return ResponseEntity.ok(chamadoService.totalChamados(usuarioLogadoService.getIdEmpresaLogada()));
	}

	@PreAuthorize("hasAuthority('ROLE_ADMIN')")
	@DeleteMapping("/deletarPorId/{id}")
	public ResponseEntity<String> deletarPorId(@PathVariable(required = true) Long id) {
		chamadoService.deleteChamadoByIdAndEmpresa(id, usuarioLogadoService.getIdEmpresaLogada());
		return ResponseEntity.ok("Chamado e suas mensagens deletados com sucesso!");
	}

}
