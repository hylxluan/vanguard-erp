package br.com.vanguarderp.service;

import br.com.vanguarderp.dto.RoleDTO;
import br.com.vanguarderp.exceptions.MsgApiException;
import br.com.vanguarderp.model.Role;
import br.com.vanguarderp.repository.RoleRepository;
import br.com.vanguarderp.repository.RoleUsuarioRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;

@Service
@Transactional(readOnly = true)
public class RoleService {

	private static final String PREFIXO_ROLE = "ROLE_";

	private static final int TAMANHO_MAXIMO_ACESSO = 50;

	private static final Pattern PADRAO_ACESSO = Pattern.compile("^ROLE_[A-Z0-9]+(_[A-Z0-9]+)*$");

	private static final Set<String> ROLES_DO_SISTEMA = Set.of("ROLE_USER", "ROLE_ADMIN", "ROLE_SUPER_ADMIN");

	@Autowired
	private RoleRepository roleRepository;

	@Autowired
	private RoleUsuarioRepository roleUsuarioRepository;

	@Autowired
	private UsuarioLogadoService usuarioLogadoService;


	@PersistenceContext
	private EntityManager entityManager;

	/* Roles são compartilhados por todas as empresas: só o administrador do sistema pode alterá-los. */
	private void exigirSuperAdmin(String operacao) {
		if (!usuarioLogadoService.isSuperAdmin()) {
			throw new MsgApiException("Apenas o administrador do sistema pode " + operacao + " acessos.", HttpStatus.FORBIDDEN);
		}
	}

	private boolean isRoleDoSistema(Role role) {
		return role.getAcesso() != null && ROLES_DO_SISTEMA.contains(role.getAcesso().toUpperCase());
	}


	private void validarFormatoAcesso(String acesso) {
		if (acesso == null || acesso.isBlank()) {
			throw new MsgApiException("Acesso deve ser informado!");
		}

		if (!acesso.startsWith(PREFIXO_ROLE)) {
			throw new MsgApiException("Nomenclatura de acesso não prefixa com '" + PREFIXO_ROLE + "'.");
		}

		if (acesso.length() == PREFIXO_ROLE.length()) {
			throw new MsgApiException("Informe o nome do acesso após o prefixo '" + PREFIXO_ROLE + "'.");
		}

		if (acesso.length() > TAMANHO_MAXIMO_ACESSO) {
			throw new MsgApiException("O acesso deve ter no máximo " + TAMANHO_MAXIMO_ACESSO + " caracteres.");
		}

		if (!PADRAO_ACESSO.matcher(acesso).matches()) {
			throw new MsgApiException("O acesso deve conter apenas letras sem acento, números e '_' (ex.: ROLE_FINANCEIRO).");
		}
	}

	@Transactional
	public RoleDTO salvar(RoleDTO dto) {
		if (dto.getId() != null) {
			throw new MsgApiException("Para cadastrar um acesso não informe o ID. Para alterar, utilize a atualização.");
		}

		Role role = new Role();
		role.setAcesso(dto.getAcesso());

		return converterParaDto(salvar(role));
	}

	@Transactional
	public Role salvar(Role role) {
		exigirSuperAdmin("cadastrar");

		validarFormatoAcesso(role.getAcesso());

		if (roleRepository.existePorAcesso(role.getAcesso())) {
			throw new MsgApiException("Já existe um role com esse acesso.");
		}

		return roleRepository.save(role);
	}

	@Transactional
	public RoleDTO atualizar(RoleDTO dto) {
		exigirSuperAdmin("atualizar");

		if (dto.getId() == null) {
			throw new MsgApiException("Informe o ID do acesso que deseja atualizar.");
		}

		Role roleExistente = roleRepository.buscarPorId(dto.getId(), null)
										   .orElseThrow(() -> new MsgApiException("Acesso não encontrado.", HttpStatus.NOT_FOUND));

		String novoAcesso = dto.getAcesso() != null ? dto.getAcesso().trim().toUpperCase() : null;

		validarFormatoAcesso(novoAcesso);

		if (novoAcesso.equals(roleExistente.getAcesso())) {
			return converterParaDto(roleExistente);
		}

		if (isRoleDoSistema(roleExistente)) {
			throw new MsgApiException("O acesso " + roleExistente.getAcesso() + " é padrão do sistema e não pode ser renomeado.");
		}

		if (roleRepository.existePorAcessoDiferenteId(roleExistente.getId(), novoAcesso)) {
			throw new MsgApiException("Já existe um role com esse acesso.");
		}

		roleExistente.setAcesso(novoAcesso);

		return converterParaDto(roleRepository.saveAndFlush(roleExistente));
	}

	public List<RoleDTO> listarRolesDto() {
		return converterListaParaDto(roleRepository.findAll());
	}

	public List<Role> getAllRoles() {
		return roleRepository.findAll();
	}

	public List<Role> buscarPorAcesso(String acesso) {
		return roleRepository.buscaPorAcesso(acesso);
	}

	public Optional<Role> buscarPorAcessoExato(String acesso) {
		return roleRepository.buscarPorAcessoExato(acesso);
	}

	public boolean existeRolePorAcesso(String acesso) {
		return roleRepository.existePorAcesso(acesso);
	}

	public boolean existeRolePorAcessoDiferenteId(Long id, String acesso) {
		return roleRepository.existePorAcessoDiferenteId(id, acesso);
	}

	@Transactional
	public void deleteRoleById(Long id) {
		exigirSuperAdmin("excluir");

		if (id == null) {
			throw new MsgApiException("Informe o ID do acesso que deseja excluir.");
		}

		Role role = roleRepository.buscarPorId(id, null)
								  .orElseThrow(() -> new MsgApiException("Acesso não encontrado.", HttpStatus.NOT_FOUND));

		if (isRoleDoSistema(role)) {
			throw new MsgApiException("O acesso " + role.getAcesso() + " é padrão do sistema e não pode ser excluído.");
		}

		long usuariosVinculados = roleUsuarioRepository.countByRole(id);

		if (usuariosVinculados > 0) {
			throw new MsgApiException("O acesso " + role.getAcesso() + " está vinculado a " + usuariosVinculados
					+ (usuariosVinculados == 1 ? " usuário" : " usuários")
					+ " e não pode ser excluído. Remova o perfil dos usuários antes de excluir.");
		}

		roleRepository.deleteById(id);
	}

	private RoleDTO converterParaDto(Role role) {
		RoleDTO dto = new RoleDTO();
		dto.setId(role.getId());
		dto.setAcesso(role.getAcesso());
		return dto;
	}

	private List<RoleDTO> converterListaParaDto(List<Role> roles) {
		return roles.stream().map(this::converterParaDto).toList();
	}

}
