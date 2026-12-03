package br.com.vanguarderp.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import br.com.vanguarderp.dto.EmpresaDTO;
import br.com.vanguarderp.service.EmpresaService;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/empresa")
public class EmpresaController {

	@Autowired
	private EmpresaService empresaService;

	@GetMapping("/logada")
	public ResponseEntity<EmpresaDTO> empresaLogada() {
		return ResponseEntity.ok(empresaService.buscarEmpresaLogadaDto());
	}

	@PreAuthorize("hasAuthority('ROLE_ADMIN')")
	@PostMapping("/atualizar")
	public ResponseEntity<EmpresaDTO> atualizar(@RequestBody @Valid EmpresaDTO dto) {
		return ResponseEntity.ok(empresaService.atualizarEmpresaLogada(dto));
	}

}
