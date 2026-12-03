package br.com.vanguarderp.service;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.vanguarderp.dto.RoleUsuarioDTO;
import br.com.vanguarderp.exceptions.MsgApiException;
import br.com.vanguarderp.model.Role;
import br.com.vanguarderp.model.RoleUsuario;
import br.com.vanguarderp.model.Usuario;
import br.com.vanguarderp.repository.RoleRepository;
import br.com.vanguarderp.repository.RoleUsuarioRepository;
import br.com.vanguarderp.repository.UsuarioRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

@Service
@Transactional(readOnly = true)
public class RoleUsuarioService {

	private static final String ROLE_ADMIN = "ROLE_ADMIN";
	private static final String ROLE_SUPER_ADMIN = "ROLE_SUPER_ADMIN";

	@Autowired
	private RoleUsuarioRepository roleUsuarioRepository;
	
	@PersistenceContext
	private EntityManager entityManager;

	@Autowired
	private UsuarioLogadoService usuarioLogadoService;

	@Autowired
	private UsuarioRepository usuarioRepository;

	@Autowired
	private RoleRepository roleRepository;

	@Transactional
	public RoleUsuarioDTO adicionarPerfil(RoleUsuarioDTO dto) {
		Long idEmpresa = usuarioLogadoService.getIdEmpresaLogada();

		Usuario usuario = buscarUsuario(dto.getUsuarioId(), idEmpresa);
		Role role = roleRepository.buscarPorId(dto.getRoleId(), null)
				.orElseThrow(() -> new MsgApiException("Perfil de acesso não encontrado."));

		validarPerfilSuperAdmin(role);

		RoleUsuario roleUsuario = new RoleUsuario();
		roleUsuario.setUsuario(usuario);
		roleUsuario.setAcesso(role);

		return converterParaDto(salvar(roleUsuario));
	}

	@Transactional
	public void removerPerfil(Long idUsuario, Long idRole) {
		Long idEmpresa = usuarioLogadoService.getIdEmpresaLogada();

		buscarUsuario(idUsuario, idEmpresa);
		Role role = roleRepository.buscarPorId(idRole, null)
				.orElseThrow(() -> new MsgApiException("Perfil de acesso não encontrado."));

		validarPerfilSuperAdmin(role);

		if (!roleUsuarioRepository.existePorUsuarioERole(idUsuario, idRole, idEmpresa)) {
			throw new MsgApiException("O usuário não possui o perfil " + role.getAcesso() + ".");
		}

		if (idUsuario.equals(usuarioLogadoService.getIdUsuarioLogado()) && ROLE_ADMIN.equalsIgnoreCase(role.getAcesso())) {
			throw new MsgApiException("Você não pode remover o seu próprio perfil de administrador.");
		}

		if (roleUsuarioRepository.countByUsuario(idUsuario, idEmpresa) <= 1) {
			throw new MsgApiException("O usuário deve ter pelo menos um perfil de acesso.");
		}

		roleUsuarioRepository.deleteByUsuarioAndRole(idUsuario, idRole, idEmpresa);
	}

	public List<RoleUsuarioDTO> listarPerfisDoUsuarioDto(Long idUsuario) {
		Long idEmpresa = usuarioLogadoService.getIdEmpresaLogada();
		buscarUsuario(idUsuario, idEmpresa);
		return roleUsuarioRepository.findAllByUsuario(idUsuario, idEmpresa).stream().map(this::converterParaDto).toList();
	}

	@Transactional
	public void removerTodosPerfisDoUsuario(Long idUsuario, Long idEmpresa) {
		roleUsuarioRepository.deleteAllByUsuario(idUsuario, idEmpresa);
	}

	private void validarPerfilSuperAdmin(Role role) {
		if (ROLE_SUPER_ADMIN.equalsIgnoreCase(role.getAcesso()) && !usuarioLogadoService.isSuperAdmin()) {
			throw new MsgApiException("Somente o administrador do sistema pode gerenciar o perfil " + ROLE_SUPER_ADMIN + ".",
					HttpStatus.FORBIDDEN);
		}
	}

	private Usuario buscarUsuario(Long idUsuario, Long idEmpresa) {
		return usuarioRepository.buscarPorId(idUsuario, idEmpresa)
				.orElseThrow(() -> new MsgApiException("Usuário não encontrado para a empresa logada."));
	}

	private RoleUsuarioDTO converterParaDto(RoleUsuario roleUsuario) {
		RoleUsuarioDTO dto = new RoleUsuarioDTO();
		dto.setId(roleUsuario.getId());
		dto.setUsuarioId(roleUsuario.getUsuario().getId());
		dto.setLogin(roleUsuario.getUsuario().getLogin());
		dto.setRoleId(roleUsuario.getAcesso().getId());
		dto.setAcesso(roleUsuario.getAcesso().getAcesso());
		return dto;
	}

	@Transactional
	public RoleUsuario salvar(RoleUsuario roleUsuario) {

		if (roleUsuario.getAcesso() == null) {
			throw new MsgApiException("Acesso deve ser informado para associar ao usuário.");
		}

		if (roleUsuario.getUsuario() == null) {
			throw new MsgApiException("Usuário deve ser informado para associar acesso.");
		}

		if (roleUsuarioRepository.existePorUsuarioERole(roleUsuario.getUsuario().getId(),
				roleUsuario.getAcesso().getId(), usuarioLogadoService.getIdEmpresaLogada())) {

			throw new MsgApiException("Já existe o acesso de: " + roleUsuario.getAcesso().getAcesso()
					+ " associado para o mesmo usuário: "
					+ roleUsuario.getUsuario().getClienteFuncionario().getPessoa().getNome());
		}

		return roleUsuarioRepository.saveAndFlush(roleUsuario);
	}

	public List<RoleUsuario> getFindAllByUsuario(Long idUsuario, Long idEmpresa) {
		return roleUsuarioRepository.findAllByUsuario(idUsuario, idEmpresa);
	}

	public List<RoleUsuario> getFindAllByRoleAndEmpresa(Long idRole, Long idEmpresa) {
		return roleUsuarioRepository.findAllByRoleAndEmpresa(idRole, idEmpresa);
	}

	public boolean existeRoleUsuarioPorUsuarioERole(Long idUsuario, Long idRole, Long idEmpresa) {
		return roleUsuarioRepository.existePorUsuarioERole(idUsuario, idRole, idEmpresa);
	}

	@Transactional
	public void deleteRoleUsuarioById(Long id) {
		roleUsuarioRepository.deleteById(id);
	}

	@Transactional
	public void deleteRoleUsuarioByUsuarioAndRole(Long idUsuario, Long idRole, Long idEmpresa) {
		roleUsuarioRepository.deleteByUsuarioAndRole(idUsuario, idRole, idEmpresa);
	}

}
