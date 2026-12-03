package br.com.vanguarderp.controller;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import br.com.vanguarderp.dto.PlanoDTO;
import br.com.vanguarderp.service.PlanoService;

/* Somente consulta: ver comentário no PlanoService */
@RestController
@RequestMapping("/api/plano")
public class PlanoController {

	@Autowired
	private PlanoService planoService;

	@GetMapping("/listar")
	public ResponseEntity<List<PlanoDTO>> listar() {
		return ResponseEntity.ok(planoService.listarPlanosDto());
	}

	@GetMapping("/buscarPorId/{id}")
	public ResponseEntity<PlanoDTO> buscarPorId(@PathVariable(required = true) Long id) {
		return ResponseEntity.ok(planoService.buscarPlanoDtoPorId(id));
	}

	@GetMapping("/buscarPorNome")
	public ResponseEntity<List<PlanoDTO>> buscarPorNome(@RequestParam String nome) {
		return ResponseEntity.ok(planoService.buscarPlanosDtoPorNome(nome));
	}

}
