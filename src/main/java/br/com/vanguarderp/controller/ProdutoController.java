package br.com.vanguarderp.controller;

import br.com.vanguarderp.dto.ProdutoDTO;
import br.com.vanguarderp.service.ProdutoService;
import br.com.vanguarderp.service.UsuarioLogadoService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/produto")
public class ProdutoController {

	@Autowired
	private ProdutoService produtoService;

	@Autowired
	private UsuarioLogadoService usuarioLogadoService;

	@PostMapping("/cadastrar")
	public ResponseEntity<ProdutoDTO> cadastrar(@RequestBody @Valid ProdutoDTO dto) {
		return ResponseEntity.ok(produtoService.salvarProduto(dto));
	}

	@PostMapping("/atualizar")
	public ResponseEntity<ProdutoDTO> atualizar(@RequestBody @Valid ProdutoDTO dto) {
		return ResponseEntity.ok(produtoService.atualizarProduto(dto));
	}

	@GetMapping("/listar")
	public ResponseEntity<List<ProdutoDTO>> listar() {
		return ResponseEntity.ok(produtoService.listarProdutosDto(usuarioLogadoService.getIdEmpresaLogada()));
	}

	@GetMapping("/paginado")
	public ResponseEntity<List<ProdutoDTO>> listarPaginado(@RequestParam(defaultValue = "0") int page,
													  @RequestParam(defaultValue = "10") int size,
													  @RequestParam(defaultValue = "id") String sort,
													  @RequestParam(defaultValue = "desc") String direction) {
		return ResponseEntity.ok(produtoService.listarProdutosPaginadoDto(usuarioLogadoService.getIdEmpresaLogada(), page, size, sort, direction));
	}

	@GetMapping("/buscarPorId/{id}")
	public ResponseEntity<ProdutoDTO> buscarPorId(@PathVariable(required = true) Long id) {
		return ResponseEntity.ok(produtoService.buscarProdutoDtoPorId(id, usuarioLogadoService.getIdEmpresaLogada()));
	}

	@GetMapping("/buscarPorNome")
	public ResponseEntity<List<ProdutoDTO>> buscarPorNome(@RequestParam String nome) {
		return ResponseEntity.ok(produtoService.buscarProdutosDtoPorNome(nome, usuarioLogadoService.getIdEmpresaLogada()));
	}

	@GetMapping("/total")
	public ResponseEntity<Long> total() {
		return ResponseEntity.ok(produtoService.totalProdutos(usuarioLogadoService.getIdEmpresaLogada()));
	}

	@PreAuthorize("hasAuthority('ROLE_ADMIN')")
	@DeleteMapping("/deletarPorId/{id}")
	public ResponseEntity<String> deletarPorId(@PathVariable(required = true) Long id) {
		produtoService.deleteProdutoByIdAndEmpresa(id, usuarioLogadoService.getIdEmpresaLogada());
		return ResponseEntity.ok("Produto deletado com sucesso!");
	}

}
