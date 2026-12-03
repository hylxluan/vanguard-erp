package br.com.vanguarderp.controller;

import br.com.vanguarderp.dto.ClienteFuncionarioDTO;
import br.com.vanguarderp.service.ClienteFuncionarioService;
import br.com.vanguarderp.service.UsuarioLogadoService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/clienteFuncionario")
public class ClienteFuncionarioController {

	@Autowired
	private ClienteFuncionarioService clienteFuncionarioService;

	@Autowired
	private UsuarioLogadoService usuarioLogadoService;

	@PostMapping("/cadastrar")
	public ResponseEntity<ClienteFuncionarioDTO> cadastrar(@RequestBody @Valid ClienteFuncionarioDTO dto) {
		return ResponseEntity.ok(clienteFuncionarioService.salvarClienteFuncionario(dto));
	}

	@PostMapping("/atualizar")
	public ResponseEntity<ClienteFuncionarioDTO> atualizar(@RequestBody @Valid ClienteFuncionarioDTO dto) {
		return ResponseEntity.ok(clienteFuncionarioService.atualizarClienteFuncionario(dto));
	}

	@GetMapping("/listar")
	public ResponseEntity<List<ClienteFuncionarioDTO>> listar() {
		return ResponseEntity.ok(clienteFuncionarioService.listarClientesFuncionariosDto(usuarioLogadoService.getIdEmpresaLogada()));
	}

	@GetMapping("/paginado")
	public ResponseEntity<List<ClienteFuncionarioDTO>> listarPaginado(@RequestParam(defaultValue = "0") int page,
													  @RequestParam(defaultValue = "10") int size,
													  @RequestParam(defaultValue = "id") String sort,
													  @RequestParam(defaultValue = "desc") String direction) {
		return ResponseEntity.ok(clienteFuncionarioService.listarClientesFuncionariosPaginadoDto(usuarioLogadoService.getIdEmpresaLogada(), page, size, sort, direction));
	}

	@GetMapping("/buscarPorId/{id}")
	public ResponseEntity<ClienteFuncionarioDTO> buscarPorId(@PathVariable(required = true) Long id) {
		return ResponseEntity.ok(clienteFuncionarioService.buscarClienteFuncionarioDtoPorId(id, usuarioLogadoService.getIdEmpresaLogada()));
	}

	@GetMapping("/buscarPorNome")
	public ResponseEntity<List<ClienteFuncionarioDTO>> buscarPorNome(@RequestParam String nome) {
		return ResponseEntity.ok(clienteFuncionarioService.buscarClientesFuncionariosDtoPorNome(nome, usuarioLogadoService.getIdEmpresaLogada()));
	}

	@GetMapping("/total")
	public ResponseEntity<Long> total() {
		return ResponseEntity.ok(clienteFuncionarioService.totalClientesFuncionarios(usuarioLogadoService.getIdEmpresaLogada()));
	}

	@PreAuthorize("hasAuthority('ROLE_ADMIN')")
	@DeleteMapping("/deletarPorId/{id}")
	public ResponseEntity<String> deletarPorId(@PathVariable(required = true) Long id) {
		clienteFuncionarioService.deletarClienteFuncionario(id, usuarioLogadoService.getIdEmpresaLogada());
		return ResponseEntity.ok("Cliente/funcionário deletado com sucesso!");
	}

}
