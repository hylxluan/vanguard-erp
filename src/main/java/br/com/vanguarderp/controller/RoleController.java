package br.com.vanguarderp.controller;

import br.com.vanguarderp.dto.RoleDTO;
import br.com.vanguarderp.service.RoleService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/role")
public class RoleController {

	@Autowired
	private RoleService roleService;

	@PreAuthorize("hasAuthority('ROLE_SUPER_ADMIN')")
	@PostMapping("/salvar")
	public ResponseEntity<RoleDTO> salvar(@RequestBody @Valid RoleDTO roleDTO) {
		return ResponseEntity.ok(roleService.salvar(roleDTO));
	}

	@PreAuthorize("hasAuthority('ROLE_SUPER_ADMIN')")
	@PostMapping("/atualizar")
	public ResponseEntity<RoleDTO> atualizar(@RequestBody @Valid RoleDTO roleDTO) {
		return ResponseEntity.ok(roleService.atualizar(roleDTO));
	}

	@GetMapping("/listar")
	public ResponseEntity<List<RoleDTO>> listar() {
		return ResponseEntity.ok(roleService.listarRolesDto());
	}

	@PreAuthorize("hasAuthority('ROLE_SUPER_ADMIN')")
	@DeleteMapping("/deletarPorId/{id}")
	public ResponseEntity<String> deletarPorId(@PathVariable(required = true) Long id) {
		roleService.deleteRoleById(id);
		return ResponseEntity.ok("Acesso deletado com sucesso!");
	}

}
