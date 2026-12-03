package br.com.vanguarderp.controller;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import br.com.vanguarderp.dto.RoleUsuarioDTO;
import br.com.vanguarderp.service.RoleUsuarioService;
import jakarta.validation.Valid;

/* Gestão dos perfis de acesso dos usuários da empresa: só administrador */
@RestController
@RequestMapping("/api/roleUsuario")
@PreAuthorize("hasAuthority('ROLE_ADMIN')")
public class RoleUsuarioController {

	@Autowired
	private RoleUsuarioService roleUsuarioService;

	@PostMapping("/adicionar")
	public ResponseEntity<RoleUsuarioDTO> adicionar(@RequestBody @Valid RoleUsuarioDTO dto) {
		return ResponseEntity.ok(roleUsuarioService.adicionarPerfil(dto));
	}

	@DeleteMapping("/remover")
	public ResponseEntity<String> remover(@RequestParam Long usuarioId, @RequestParam Long roleId) {
		roleUsuarioService.removerPerfil(usuarioId, roleId);
		return ResponseEntity.ok("Perfil de acesso removido do usuário com sucesso!");
	}

	@GetMapping("/listarPorUsuario/{usuarioId}")
	public ResponseEntity<List<RoleUsuarioDTO>> listarPorUsuario(@PathVariable(required = true) Long usuarioId) {
		return ResponseEntity.ok(roleUsuarioService.listarPerfisDoUsuarioDto(usuarioId));
	}

}
