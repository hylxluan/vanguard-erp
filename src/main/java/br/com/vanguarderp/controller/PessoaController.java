package br.com.vanguarderp.controller;

import br.com.vanguarderp.dto.PessoaDTO;
import br.com.vanguarderp.service.PessoaService;
import br.com.vanguarderp.service.UsuarioLogadoService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/pessoa")
public class PessoaController {

	@Autowired
	private PessoaService pessoaService;

	@Autowired
	private UsuarioLogadoService usuarioLogadoService;

	@PostMapping("/cadastrar")
	public ResponseEntity<PessoaDTO> cadastrar(@RequestBody @Valid PessoaDTO dto) {
		return ResponseEntity.ok(pessoaService.salvarPessoa(dto));
	}

	@PostMapping("/atualizar")
	public ResponseEntity<PessoaDTO> atualizar(@RequestBody @Valid PessoaDTO dto) {
		return ResponseEntity.ok(pessoaService.atualizarPessoa(dto));
	}

	@GetMapping("/listar")
	public ResponseEntity<List<PessoaDTO>> listar() {
		return ResponseEntity.ok(pessoaService.listarPessoasDto(usuarioLogadoService.getIdEmpresaLogada()));
	}

	@GetMapping("/paginado")
	public ResponseEntity<List<PessoaDTO>> listarPaginado(@RequestParam(defaultValue = "0") int page,
													  @RequestParam(defaultValue = "10") int size,
													  @RequestParam(defaultValue = "id") String sort,
													  @RequestParam(defaultValue = "desc") String direction) {
		return ResponseEntity.ok(pessoaService.listarPessoasPaginadoDto(usuarioLogadoService.getIdEmpresaLogada(), page, size, sort, direction));
	}

	@GetMapping("/buscarPorId/{id}")
	public ResponseEntity<PessoaDTO> buscarPorId(@PathVariable(required = true) Long id) {
		return ResponseEntity.ok(pessoaService.buscarPessoaDtoPorId(id, usuarioLogadoService.getIdEmpresaLogada()));
	}

	@GetMapping("/buscarPorNome")
	public ResponseEntity<List<PessoaDTO>> buscarPorNome(@RequestParam String nome) {
		return ResponseEntity.ok(pessoaService.buscarPessoasDtoPorNome(nome, usuarioLogadoService.getIdEmpresaLogada()));
	}

	@GetMapping("/total")
	public ResponseEntity<Long> total() {
		return ResponseEntity.ok(pessoaService.totalPessoas(usuarioLogadoService.getIdEmpresaLogada()));
	}

	@PreAuthorize("hasAuthority('ROLE_ADMIN')")
	@DeleteMapping("/deletarPorId/{id}")
	public ResponseEntity<String> deletarPorId(@PathVariable(required = true) Long id) {
		pessoaService.deletePessoaByIdAndEmpresa(id, usuarioLogadoService.getIdEmpresaLogada());
		return ResponseEntity.ok("Pessoa deletada com sucesso!");
	}

}
