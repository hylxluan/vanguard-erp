package br.com.vanguarderp.controller;

import br.com.vanguarderp.dto.MovimentacaoProdutoDTO;
import br.com.vanguarderp.service.MovimentacaoProdutoService;
import br.com.vanguarderp.service.UsuarioLogadoService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/movimentacaoProduto")
public class MovimentacaoProdutoController {

	@Autowired
	private MovimentacaoProdutoService movimentacaoProdutoService;

	@Autowired
	private UsuarioLogadoService usuarioLogadoService;

	@PostMapping("/cadastrar")
	public ResponseEntity<MovimentacaoProdutoDTO> cadastrar(@RequestBody @Valid MovimentacaoProdutoDTO dto) {
		return ResponseEntity.ok(movimentacaoProdutoService.salvarMovimentacao(dto));
	}

	@PostMapping("/atualizar")
	public ResponseEntity<MovimentacaoProdutoDTO> atualizar(@RequestBody @Valid MovimentacaoProdutoDTO dto) {
		return ResponseEntity.ok(movimentacaoProdutoService.atualizarMovimentacao(dto));
	}

	@GetMapping("/listar")
	public ResponseEntity<List<MovimentacaoProdutoDTO>> listar() {
		return ResponseEntity.ok(movimentacaoProdutoService.listarMovimentacoesDto(usuarioLogadoService.getIdEmpresaLogada()));
	}

	@GetMapping("/paginado")
	public ResponseEntity<List<MovimentacaoProdutoDTO>> listarPaginado(@RequestParam(defaultValue = "0") int page,
													  @RequestParam(defaultValue = "10") int size,
													  @RequestParam(defaultValue = "id") String sort,
													  @RequestParam(defaultValue = "desc") String direction) {
		return ResponseEntity.ok(movimentacaoProdutoService.listarMovimentacoesPaginadoDto(usuarioLogadoService.getIdEmpresaLogada(), page, size, sort, direction));
	}

	@GetMapping("/buscarPorId/{id}")
	public ResponseEntity<MovimentacaoProdutoDTO> buscarPorId(@PathVariable(required = true) Long id) {
		return ResponseEntity.ok(movimentacaoProdutoService.buscarMovimentacaoDtoPorId(id, usuarioLogadoService.getIdEmpresaLogada()));
	}

	@GetMapping("/total")
	public ResponseEntity<Long> total() {
		return ResponseEntity.ok(movimentacaoProdutoService.totalMovimentacoesProduto(usuarioLogadoService.getIdEmpresaLogada()));
	}

	@PreAuthorize("hasAuthority('ROLE_ADMIN')")
	@DeleteMapping("/deletarPorId/{id}")
	public ResponseEntity<String> deletarPorId(@PathVariable(required = true) Long id) {
		movimentacaoProdutoService.deletarMovimentacao(id, usuarioLogadoService.getIdEmpresaLogada());
		return ResponseEntity.ok("Movimentação deletada e estoque estornado com sucesso!");
	}

	@GetMapping("/listarPorProduto/{produtoId}")
	public ResponseEntity<List<MovimentacaoProdutoDTO>> listarPorProduto(@PathVariable(required = true) Long produtoId) {
		return ResponseEntity.ok(movimentacaoProdutoService.listarMovimentacoesDoProdutoDto(produtoId, usuarioLogadoService.getIdEmpresaLogada()));
	}

	@GetMapping("/listarPorPedido/{pedidoId}")
	public ResponseEntity<List<MovimentacaoProdutoDTO>> listarPorPedido(@PathVariable(required = true) Long pedidoId) {
		return ResponseEntity.ok(movimentacaoProdutoService.listarMovimentacoesDoPedidoDto(pedidoId, usuarioLogadoService.getIdEmpresaLogada()));
	}

}
