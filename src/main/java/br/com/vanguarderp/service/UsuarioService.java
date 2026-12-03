package br.com.vanguarderp.service;

import br.com.vanguarderp.dto.AlterarSenhaDTO;
import br.com.vanguarderp.dto.LoginDTO;
import br.com.vanguarderp.dto.TokenDTO;
import br.com.vanguarderp.dto.UsuarioDTO;
import br.com.vanguarderp.exceptions.MsgApiException;
import br.com.vanguarderp.model.ClienteFuncionario;
import br.com.vanguarderp.model.Role;
import br.com.vanguarderp.model.RoleUsuario;
import br.com.vanguarderp.model.Usuario;
import br.com.vanguarderp.repository.UsuarioRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.transaction.Transactional;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
public class UsuarioService {

	@Autowired
	private UsuarioRepository usuarioRepository;
	
	@PersistenceContext
	private EntityManager entityManager;
	
	@Autowired
	private JwtService jwtService;
	
	@Autowired
	private UsuarioLogadoService usuarioLogadoService;
	
	@Autowired
	private ClienteFuncionarioService clienteFuncionarioService;

	@Autowired
	private PasswordEncoder passwordEncoder;
	
	@Autowired
	private RoleService roleService;
	
	@Autowired
	private RoleUsuarioService usuarioRoleService;
	
	@Autowired
	private AuthenticationManager authenticationManager;

	@Autowired
	private RoleUsuarioService roleUsuarioService;
	
	public TokenDTO login(LoginDTO login) {
		Usuario usuario = usuarioRepository.buscarPorLogin(login.getLogin());
		
		if (usuario == null) {
			throw new MsgApiException("Usuário não encontrado", HttpStatus.UNAUTHORIZED);
		}

		if (!usuario.isEnabled()) {
			throw new MsgApiException("Usuário está bloqueado ou inativo!", HttpStatus.FORBIDDEN);
		}

		if (usuario.getEmpresa().getBloqueio()) {
			throw new MsgApiException("Empresa do usuário está bloqueada!", HttpStatus.FORBIDDEN);
		}

		if (!passwordEncoder.matches(login.getSenha(), usuario.getSenha())) {
			throw new MsgApiException("Senha inválida", HttpStatus.UNAUTHORIZED);
		}
		
		authenticationManager.authenticate(new UsernamePasswordAuthenticationToken(login.getLogin(), login.getSenha()));
		
		String token = jwtService.gerarToken(usuario);
		
		usuarioRepository.updateAccessTokenLogin(usuario.getId(), token, usuario.getEmpresa().getId());
		
		return new TokenDTO(token);
	}
	
	
	@Transactional
	public UsuarioDTO salvarUsuario(UsuarioDTO usuarioDTO) {
		
		if (!usuarioLogadoService.isAdmin()) {
			throw new MsgApiException("Apenas usuários administradores podem criar novos usuários!");
		}

		if (usuarioRepository.existePorLogin(usuarioDTO.getLogin(), usuarioLogadoService.getIdEmpresaLogada())) {
			throw new MsgApiException("Já existe um usuário com este login");
		}


		if (usuarioDTO.getSenha().length() < 5) {
			throw new MsgApiException("A senha deve ter no mínimo 5 caracteres");
		}
		
		if (usuarioRepository.existePorPessoa(usuarioDTO.getPessoaId(), usuarioLogadoService.getIdEmpresaLogada())) {
			
			throw new MsgApiException("Já existe um usuário vinculado a esta pessoa.");
		}
		
		ClienteFuncionario clienteFuncionario = clienteFuncionarioService.findByPessoa(usuarioDTO.getPessoaId(), usuarioLogadoService.getIdEmpresaLogada());

		if  (clienteFuncionario == null) {
			throw new MsgApiException("Não foi informado o registro de pessoa/ cliente ou funcioário para o usuário.");
		}
		
		List<Role> roles = roleService.buscarPorAcesso("ROLE_USER");

		Usuario usuario = new Usuario();

		usuario.setLogin(usuarioDTO.getLogin());
		usuario.setSenha(passwordEncoder.encode(usuarioDTO.getSenha()));
		usuario.setLiberado(usuarioDTO.isLiberado());
		usuario.setClienteFuncionario(clienteFuncionario);
		usuario.setEmpresa(usuarioLogadoService.getEmpresaLogada());
		usuario = usuarioRepository.saveAndFlush(usuario);

		for (Role role : roles) {
			RoleUsuario roleUsuario = new RoleUsuario();
			roleUsuario.setUsuario(usuario);
			roleUsuario.setAcesso(role);
			roleUsuarioService.salvar(roleUsuario);
		}

		clienteFuncionario.setUsuario(usuario);
		clienteFuncionarioService.salvar(clienteFuncionario);

		usuarioDTO.setPessoa(clienteFuncionario.getPessoa().getNome());
		usuarioDTO.setEmpresa(usuario.getEmpresa().getPessoa().getNome());
		usuarioDTO.setClienteFuncionario(clienteFuncionario.getId());
		usuarioDTO.setTipoClienteFuncionario(usuario.getClienteFuncionario().getTipoClienteFuncionario().name());
		usuarioDTO.setId(usuario.getId());
		usuarioDTO.setSenha("*****");

		
		return usuarioDTO;
	}
	
	public UsuarioDTO atualizarUsuario(UsuarioDTO usuarioDto) {
		
		if (!usuarioLogadoService.isAdmin()) {
			throw new MsgApiException("Apenas usuários administradores podem atualizar usuários!");
		}
		
		if (usuarioRepository.existeOutroUsuarioComPessoa(usuarioDto.getPessoaId(), usuarioDto.getId(), usuarioLogadoService.getIdEmpresaLogada())) {
			throw new MsgApiException("Já existe outro usuário vinculado a esta pessoa.");
		}

		ClienteFuncionario clienteFuncionario = clienteFuncionarioService.findByPessoa(usuarioDto.getPessoaId(), usuarioLogadoService.getIdEmpresaLogada());
		
		if (clienteFuncionario == null) {
			throw new MsgApiException("Pessoa não encontrada para atualizar o usuário.");
		}

		Usuario usuarioExistente = usuarioRepository.buscarPorId(usuarioDto.getId(), usuarioLogadoService.getIdEmpresaLogada()).get();

		if (usuarioExistente == null) {
			throw new MsgApiException("Usuário não encontrado para atualização.");
		}

		usuarioExistente.setLogin(usuarioDto.getLogin());
		usuarioExistente.setLiberado(usuarioDto.isLiberado());
		usuarioExistente.setClienteFuncionario(clienteFuncionario);
		usuarioExistente.setEmpresa(usuarioLogadoService.getEmpresaLogada());
		usuarioExistente = usuarioRepository.saveAndFlush(usuarioExistente);
		
		usuarioExistente.setEmpresa(usuarioLogadoService.getEmpresaLogada());
		usuarioExistente.setClienteFuncionario(clienteFuncionario);


		usuarioDto.setPessoa(clienteFuncionario.getPessoa().getNome());
		usuarioDto.setEmpresa(usuarioExistente.getEmpresa().getPessoa().getNome());
		usuarioDto.setClienteFuncionario(clienteFuncionario.getId());
		usuarioDto.setTipoClienteFuncionario(usuarioExistente.getClienteFuncionario().getTipoClienteFuncionario().name());
		usuarioDto.setId(usuarioExistente.getId());
		usuarioDto.setSenha("*****");
		
		
		return usuarioDto;
		
	}
	
	public void alterarSenhaUsuario(AlterarSenhaDTO dto) {

		if (!usuarioLogadoService.isAdmin() && !usuarioLogadoService.getIdUsuarioLogado().equals(dto.getIdUsuario())) {
			throw new MsgApiException("Você só pode alterar sua própria senha!", HttpStatus.FORBIDDEN);
		}

		if (!dto.getNovaSenha().equals(dto.getConfirmarNovaSenha())) {
			throw new MsgApiException("A nova senha e a confirmação da nova senha não coincidem!");
		}

		Usuario usuarioRecuperado = usuarioRepository.buscarPorId(dto.getIdUsuario(), usuarioLogadoService.getIdEmpresaLogada())
				.orElseThrow(() -> new MsgApiException("Usuário não encontrado para alteração de senha."));

		if (!usuarioRecuperado.isEnabled()) {
			throw new MsgApiException("Usuário bloqueado, entre em contato com o administrador do sistema.", HttpStatus.FORBIDDEN);
		}
		
		if (usuarioRecuperado.getEmpresa().getBloqueio()) {
			throw new MsgApiException("A empresa está bloqueada. Não é possível alterar a senha do usuário, entre em contato com o administrador do sistema!");
		}

		if (!passwordEncoder.matches(dto.getSenhaAtual(), usuarioRecuperado.getSenha())) {
			throw new MsgApiException("Senha atual inválida.");
		}

		if (dto.getNovaSenha().equals(dto.getSenhaAtual())) {
			throw new MsgApiException("A senha nova não pode ser igual à senha atual.");
		}
		
		usuarioRecuperado.setSenha(passwordEncoder.encode(dto.getNovaSenha()));
		
		usuarioRepository.saveAndFlush(usuarioRecuperado);
	}
	
	
	public List<Usuario> getAllUsuarios(Long idEmpresa) {
		return usuarioRepository.findAll(idEmpresa);
	}

	public Usuario getBuscarPorLogin(String login) {
		return usuarioRepository.buscarPorLogin(login);
	}

	public List<Usuario> getBuscaPorNome(String nome, Long idEmpresa) {
		return usuarioRepository.buscaPorNome(nome, idEmpresa);
	}

	public boolean existeUsuarioPorLogin(String login, Long idEmpresa) {
		return usuarioRepository.existePorLogin(login, idEmpresa);
	}

	public boolean existeUsuarioPorPessoa(Long idPessoa, Long idEmpresa) {
		return usuarioRepository.existePorPessoa(idPessoa, idEmpresa);
	}

	public boolean existeUsuarioPorNome(String nome, Long idEmpresa) {
		return usuarioRepository.existePorNome(nome, idEmpresa);
	}

	public boolean existeUsuarioPorNomeDiferenteId(Long id, String nome, Long idEmpresa) {
		return usuarioRepository.existePorNomeDiferenteId(id, nome, idEmpresa);
	}

	public boolean existeOutroUsuarioComPessoa(Long pessoaId, Long usuarioId, Long idEmpresa) {
		return usuarioRepository.existeOutroUsuarioComPessoa(pessoaId, usuarioId, idEmpresa);
	}

	@Transactional
	public void deleteUsuarioByIdAndEmpresa(Long id, Long idEmpresa) {
		if (!usuarioRepository.existePorId(id, idEmpresa)) {
			throw new MsgApiException("Usuário não encontrado para a empresa logada, portanto não pode ser deletado.");
		}

		if (id.equals(usuarioLogadoService.getIdUsuarioLogado())) {
			throw new MsgApiException("Você não pode deletar o seu próprio usuário.");
		}

		clienteFuncionarioService.removeUsuarioClienteFuncionario(id, idEmpresa);
		/* role_usuario tem FK para usuario: sem isso o delete do usuário sempre falha */
		roleUsuarioService.removerTodosPerfisDoUsuario(id, idEmpresa);
		usuarioRepository.deleteById(id, idEmpresa);
	}

	public void updateAccessTokenLogin(Long id, String token, Long idEmpresa) {
		usuarioRepository.updateAccessTokenLogin(id, token, idEmpresa);
	}

	public Page<Usuario> listarUsuariosPaginado(Long empresaId, Pageable pageable) {
		return usuarioRepository.listarPaginado(empresaId, pageable);
	}

	public List<UsuarioDTO> listarUsuariosPaginadoDto(Long empresaId, Pageable pageable) {
		return converterListaUsuariosDTO(usuarioRepository.listarPaginado(empresaId, pageable).getContent());
	}

	/* O campo de ordenação vai concatenado no JPQL, então só aceita campos da whitelist */
	private static final Map<String, String> CAMPOS_ORDENACAO_USUARIO = Map.of(
			"id", "id",
			"login", "login",
			"liberado", "liberado",
			"pessoa", "clienteFuncionario.pessoa.nome");

	private static final int TAMANHO_MAXIMO_PAGINA = 100;

	public List<UsuarioDTO> listarUsuariosPaginadoDto(Long empresaId, int page, int size, String sort, String direction) {
		if (page < 0) {
			throw new MsgApiException("A página deve ser maior ou igual a 0.");
		}

		if (size < 1 || size > TAMANHO_MAXIMO_PAGINA) {
			throw new MsgApiException("O tamanho da página deve estar entre 1 e " + TAMANHO_MAXIMO_PAGINA + ".");
		}

		String campoOrdenacao = CAMPOS_ORDENACAO_USUARIO.get(sort);
		if (campoOrdenacao == null) {
			throw new MsgApiException("Campo de ordenação inválido: " + sort + ". Use: id, login, liberado ou pessoa.");
		}

		Sort.Direction sortDirection;
		if ("asc".equalsIgnoreCase(direction)) {
			sortDirection = Sort.Direction.ASC;
		} else if ("desc".equalsIgnoreCase(direction)) {
			sortDirection = Sort.Direction.DESC;
		} else {
			throw new MsgApiException("Direção de ordenação inválida: " + direction + ". Use asc ou desc.");
		}

		return listarUsuariosPaginadoDto(empresaId, PageRequest.of(page, size, Sort.by(sortDirection, campoOrdenacao)));
	}

	public long totalUsuarios(Long empresaId) {
		return usuarioRepository.total(empresaId);
	}

	public Optional<Usuario> buscarUsuarioPorId(Long id, Long empresaId) {
		return usuarioRepository.buscarPorId(id, empresaId);
	}

	public UsuarioDTO buscarUsuarioDtoPorId(Long id, Long empresaId) {
		Optional<Usuario> usuarioRecuperado = buscarUsuarioPorId(id, empresaId);

		if (!usuarioRecuperado.isPresent()) {
			throw new MsgApiException("Usuário não foi encontrado.");
		}

		Usuario usuario = usuarioRecuperado.get();
		UsuarioDTO dto = new UsuarioDTO();
		dto.setId(usuario.getId());
		dto.setLogin(usuario.getLogin());
		dto.setLiberado(usuario.getLiberado());
		dto.setPessoa(usuario.getClienteFuncionario().getPessoa().getNome());
		dto.setClienteFuncionario(usuario.getClienteFuncionario().getId());
		dto.setEmpresa(usuario.getEmpresa().getPessoa().getNome());
		dto.setTipoClienteFuncionario(usuario.getClienteFuncionario().getTipoClienteFuncionario().name());

		return dto;
	}

	public List<Usuario> buscarUsuariosPorIds(Iterable<Long> ids, Long empresaId) {
		return usuarioRepository.buscarPorIds(ids, empresaId);
	}

	public boolean existeUsuarioPorId(Long id, Long empresaId) {
		return usuarioRepository.existePorId(id, empresaId);
	}

	public List<UsuarioDTO> listarUsuarios(Long empresaId) {

		List<UsuarioDTO> listaUsuariosDto = new ArrayList<>();
		List<Usuario> usuarios = usuarioRepository.listar(empresaId);
		for (Usuario usuario : usuarios) {
			UsuarioDTO dto = new UsuarioDTO();
			dto.setId(usuario.getId());
			dto.setLogin(usuario.getLogin());
			dto.setLiberado(usuario.getLiberado());
			dto.setPessoa(usuario.getClienteFuncionario().getPessoa().getNome());
			dto.setPessoaId(usuario.getClienteFuncionario().getPessoa().getId());
			dto.setSenha("*****");
			dto.setClienteFuncionario(usuario.getClienteFuncionario().getId());
			dto.setEmpresa(usuario.getEmpresa().getPessoa().getNome());
			dto.setTipoClienteFuncionario(usuario.getClienteFuncionario().getTipoClienteFuncionario().name());

			listaUsuariosDto.add(dto);
		}

		return listaUsuariosDto;
	}

	public long deletarUsuariosPorIds(Iterable<Long> ids, Long empresaId) {
		return usuarioRepository.deletarAllPorIds(ids, empresaId);
	}

	public long deletarTodosUsuarios(Long empresaId) {
		return usuarioRepository.deletarAll(empresaId);
	}

	private UsuarioDTO converterUsuarioDTO(Usuario usuario) {
		UsuarioDTO dto = new UsuarioDTO();
		dto.setId(usuario.getId());
		dto.setLogin(usuario.getLogin());
		dto.setLiberado(usuario.getLiberado());
		dto.setPessoa(usuario.getClienteFuncionario().getPessoa().getNome());
		dto.setPessoaId(usuario.getClienteFuncionario().getPessoa().getId());
		dto.setSenha("*****");
		dto.setClienteFuncionario(usuario.getClienteFuncionario().getId());
		dto.setEmpresa(usuario.getEmpresa().getPessoa().getNome());
		dto.setTipoClienteFuncionario(usuario.getClienteFuncionario().getTipoClienteFuncionario().name());
		return dto;
	}

	private List<UsuarioDTO> converterListaUsuariosDTO(List<Usuario> usuarios) {
		return usuarios.stream().map(this::converterUsuarioDTO).toList();
	}


}
