package br.com.vanguarderp.controller;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import br.com.vanguarderp.dto.RoleDTO;
import br.com.vanguarderp.service.RoleService;

/* Perfis de acesso são fixos do sistema (ROLE_USER, ROLE_ADMIN): somente consulta */
@RestController
@RequestMapping("/api/role")
public class RoleController {

	@Autowired
	private RoleService roleService;

	@GetMapping("/listar")
	public ResponseEntity<List<RoleDTO>> listar() {
		return ResponseEntity.ok(roleService.listarRolesDto());
	}

}
