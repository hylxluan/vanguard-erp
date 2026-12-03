package br.com.vanguarderp.controller;

import br.com.vanguarderp.dto.PedidoDTO;
import br.com.vanguarderp.service.PedidoService;
import br.com.vanguarderp.service.UsuarioLogadoService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/pedido")
public class PedidoController {

	@Autowired
	private PedidoService pedidoService;

	@Autowired
	private UsuarioLogadoService usuarioLogadoService;

	@PostMapping("/cadastrar")
	public ResponseEntity<PedidoDTO> cadastrar(@RequestBody @Valid PedidoDTO dto) {
		return ResponseEntity.ok(pedidoService.salvarPedido(dto));
	}

	@PostMapping("/atualizar")
	public ResponseEntity<PedidoDTO> atualizar(@RequestBody @Valid PedidoDTO dto) {
		return ResponseEntity.ok(pedidoService.atualizarPedido(dto));
	}

	@GetMapping("/listar")
	public ResponseEntity<List<PedidoDTO>> listar() {
		return ResponseEntity.ok(pedidoService.listarPedidosDto(usuarioLogadoService.getIdEmpresaLogada()));
	}

	@GetMapping("/paginado")
	public ResponseEntity<List<PedidoDTO>> listarPaginado(@RequestParam(defaultValue = "0") int page,
													  @RequestParam(defaultValue = "10") int size,
													  @RequestParam(defaultValue = "id") String sort,
													  @RequestParam(defaultValue = "desc") String direction) {
		return ResponseEntity.ok(pedidoService.listarPedidosPaginadoDto(usuarioLogadoService.getIdEmpresaLogada(), page, size, sort, direction));
	}

	@GetMapping("/buscarPorId/{id}")
	public ResponseEntity<PedidoDTO> buscarPorId(@PathVariable(required = true) Long id) {
		return ResponseEntity.ok(pedidoService.buscarPedidoDtoPorId(id, usuarioLogadoService.getIdEmpresaLogada()));
	}

	@GetMapping("/buscarPorNumero")
	public ResponseEntity<List<PedidoDTO>> buscarPorNumero(@RequestParam String numeroPedido) {
		return ResponseEntity.ok(pedidoService.buscarPedidosDtoPorNumero(numeroPedido, usuarioLogadoService.getIdEmpresaLogada()));
	}

	@GetMapping("/total")
	public ResponseEntity<Long> total() {
		return ResponseEntity.ok(pedidoService.totalPedidos(usuarioLogadoService.getIdEmpresaLogada()));
	}

	@PreAuthorize("hasAuthority('ROLE_ADMIN')")
	@DeleteMapping("/deletarPorId/{id}")
	public ResponseEntity<String> deletarPorId(@PathVariable(required = true) Long id) {
		pedidoService.deletePedidoByIdAndEmpresa(id, usuarioLogadoService.getIdEmpresaLogada());
		return ResponseEntity.ok("Pedido deletado com sucesso!");
	}

}
