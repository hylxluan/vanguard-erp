package br.com.vanguarderp.controller;

import br.com.vanguarderp.dto.ItemPedidoDTO;
import br.com.vanguarderp.service.ItemPedidoService;
import br.com.vanguarderp.service.UsuarioLogadoService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/itemPedido")
public class ItemPedidoController {

	@Autowired
	private ItemPedidoService itemPedidoService;

	@Autowired
	private UsuarioLogadoService usuarioLogadoService;

	@PostMapping("/cadastrar")
	public ResponseEntity<ItemPedidoDTO> cadastrar(@RequestBody @Valid ItemPedidoDTO dto) {
		return ResponseEntity.ok(itemPedidoService.salvarItemPedido(dto));
	}

	@PostMapping("/atualizar")
	public ResponseEntity<ItemPedidoDTO> atualizar(@RequestBody @Valid ItemPedidoDTO dto) {
		return ResponseEntity.ok(itemPedidoService.atualizarItemPedido(dto));
	}

	@GetMapping("/buscarPorId/{id}")
	public ResponseEntity<ItemPedidoDTO> buscarPorId(@PathVariable(required = true) Long id) {
		return ResponseEntity.ok(itemPedidoService.buscarItemPedidoDtoPorId(id, usuarioLogadoService.getIdEmpresaLogada()));
	}

	@DeleteMapping("/deletarPorId/{id}")
	public ResponseEntity<String> deletarPorId(@PathVariable(required = true) Long id) {
		itemPedidoService.deletarItemPedido(id, usuarioLogadoService.getIdEmpresaLogada());
		return ResponseEntity.ok("Item removido do pedido com sucesso!");
	}

	@GetMapping("/listarPorPedido/{pedidoId}")
	public ResponseEntity<List<ItemPedidoDTO>> listarPorPedido(@PathVariable(required = true) Long pedidoId) {
		return ResponseEntity.ok(itemPedidoService.listarItensDoPedidoDto(pedidoId, usuarioLogadoService.getIdEmpresaLogada()));
	}

}
