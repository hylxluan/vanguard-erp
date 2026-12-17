package br.com.vanguarderp.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.setup.MockMvcBuilders.webAppContextSetup;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.web.context.WebApplicationContext;

import com.jayway.jsonpath.JsonPath;

import br.com.vanguarderp.enums.TipoClienteFuncionario;
import br.com.vanguarderp.model.Pessoa;
import br.com.vanguarderp.model.Role;
import br.com.vanguarderp.model.Usuario;

public class TestRoleController extends BaseControllerTest {

	private static final String MSG_NAO_AUTENTICADO = "Usuário não autenticado ou token inválido!";
	private static final String MSG_SEM_PERMISSAO = "Usuário autenticado, mas não possui acesso a determinado recurso!";

	@Autowired
	private WebApplicationContext context;

	private void autenticarComoSuperAdmin() {
		autenticarComo(criarUsuario("ROLE_SUPER_ADMIN").getId());
	}

	/* O usuário 1 do banco de testes também é ROLE_SUPER_ADMIN, então cria um admin só da empresa. */
	private void autenticarComoAdminDaEmpresa() {
		autenticarComo(criarUsuario("ROLE_ADMIN").getId());
	}

	private Role roleAvulso() {
		return role("ROLE_TESTE_" + sufixo().toUpperCase());
	}

	/* ===================== Cadastro ===================== */

	@Test
	public void superAdminCadastraRole() throws Exception {
		autenticarComoSuperAdmin();
		String acesso = "role_financeiro_" + sufixo();

		postJson("/api/role/salvar", mapa("acesso", acesso))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.id").exists())
				.andExpect(jsonPath("$.acesso").value(acesso.toUpperCase()));
	}

	@Test
	public void adminDaEmpresaNaoCadastraRole() throws Exception {
		autenticarComoAdminDaEmpresa();
		postJson("/api/role/salvar", mapa("acesso", "ROLE_INVASAO_" + sufixo().toUpperCase()))
				.andExpect(status().isForbidden());
	}

	@Test
	public void usuarioComumNaoCadastraRole() throws Exception {
		autenticarComoUsuarioComum();

		postJson("/api/role/salvar", mapa("acesso", "ROLE_INVASAO_" + sufixo().toUpperCase()))
				.andExpect(status().isForbidden());
	}

	@Test
	public void cadastrarRoleDuplicadoRetorna400() throws Exception {
		autenticarComoSuperAdmin();

		postJson("/api/role/salvar", mapa("acesso", "role_admin"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Já existe um role com esse acesso."));
	}

	/* ===================== Atualização ===================== */

	@Test
	public void superAdminAtualizaRole() throws Exception {
		autenticarComoSuperAdmin();
		Role role = roleAvulso();
		String novoAcesso = "ROLE_RENOMEADO_" + sufixo().toUpperCase();

		postJson("/api/role/atualizar", mapa("id", role.getId(), "acesso", novoAcesso))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.id").value(role.getId()))
				.andExpect(jsonPath("$.acesso").value(novoAcesso));
	}

	@Test
	public void adminDaEmpresaNaoAtualizaRole() throws Exception {
		autenticarComoAdminDaEmpresa();
		Role role = roleAvulso();

		postJson("/api/role/atualizar", mapa("id", role.getId(), "acesso", "ROLE_INVASAO_" + sufixo().toUpperCase()))
				.andExpect(status().isForbidden());
	}

	@Test
	public void atualizarParaAcessoDeOutroIdRetorna400() throws Exception {
		autenticarComoSuperAdmin();
		Role role = roleAvulso();

		postJson("/api/role/atualizar", mapa("id", role.getId(), "acesso", "ROLE_ADMIN"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Já existe um role com esse acesso."));
	}

	@Test
	public void renomearRolePadraoRetorna400() throws Exception {
		autenticarComoSuperAdmin();

		postJson("/api/role/atualizar", mapa("id", role("ROLE_USER").getId(), "acesso", "ROLE_CLIENTE"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("O acesso ROLE_USER é padrão do sistema e não pode ser renomeado."));
	}

	/* ===================== Exclusão ===================== */

	@Test
	public void superAdminExcluiRoleSemVinculo() throws Exception {
		autenticarComoSuperAdmin();
		Role role = roleAvulso();

		deleteUrl("/api/role/deletarPorId/" + role.getId())
				.andExpect(status().isOk());

		assertFalse(roleRepository.buscarPorAcessoExato(role.getAcesso()).isPresent());
	}

	@Test
	public void excluirRolePadraoRetorna400() throws Exception {
		autenticarComoSuperAdmin();

		for (String acesso : new String[] {"ROLE_USER", "ROLE_ADMIN", "ROLE_SUPER_ADMIN"}) {
			deleteUrl("/api/role/deletarPorId/" + role(acesso).getId())
					.andExpect(status().isBadRequest())
					.andExpect(jsonPath("$.message").value("O acesso " + acesso + " é padrão do sistema e não pode ser excluído."));
		}
	}

	@Test
	public void excluirRoleVinculadoAUsuarioRetorna400() throws Exception {
		String acesso = "ROLE_VINCULADO_" + sufixo().toUpperCase();
		criarUsuario(acesso);
		autenticarComoSuperAdmin();

		deleteUrl("/api/role/deletarPorId/" + role(acesso).getId())
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("O acesso " + acesso
						+ " está vinculado a 1 usuário e não pode ser excluído. Remova o perfil dos usuários antes de excluir."));

		assertTrue(roleRepository.buscarPorAcessoExato(acesso).isPresent());
	}

	@Test
	public void excluirRoleInexistenteRetorna404() throws Exception {
		autenticarComoSuperAdmin();

		deleteUrl("/api/role/deletarPorId/" + ID_INEXISTENTE)
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.message").value("Acesso não encontrado."));
	}

	@Test
	public void adminDaEmpresaNaoExcluiRole() throws Exception {
		autenticarComoAdminDaEmpresa();
		Role role = roleAvulso();

		deleteUrl("/api/role/deletarPorId/" + role.getId())
				.andExpect(status().isForbidden());

		assertTrue(roleRepository.buscarPorAcessoExato(role.getAcesso()).isPresent());
	}

	@Test
	public void usuarioComumNaoExcluiRole() throws Exception {
		Role role = roleAvulso();
		autenticarComoUsuarioComum();

		deleteUrl("/api/role/deletarPorId/" + role.getId())
				.andExpect(status().isForbidden());

		assertTrue(roleRepository.buscarPorAcessoExato(role.getAcesso()).isPresent());
	}

	/* ===================== Cadastro de usuário usa só o ROLE_USER exato ===================== */

	@Test
	public void novoUsuarioRecebeSomenteRoleUserMesmoComRoleParecido() throws Exception {
		role("ROLE_USER_" + sufixo().toUpperCase());
		role("ROLE_SUPER_USER_" + sufixo().toUpperCase());

		Pessoa pessoa = criarPessoa("Pessoa Role Exato " + sufixo());
		criarClienteFuncionario(pessoa, TipoClienteFuncionario.FUNCIONARIO);

		Long idUsuario = idDaResposta(postJson("/api/usuario/cadastrar",
				mapa("login", "role.exato." + sufixo() + "@vanguard.test", "senha", "senha123", "pessoaId", pessoa.getId()))
				.andExpect(status().isOk()));

		var perfis = roleUsuarioRepository.findAllByUsuario(idUsuario, EMPRESA_ID);
		assertEquals(1, perfis.size());
		assertEquals("ROLE_USER", perfis.get(0).getAcesso().getAcesso());
	}

	/* ===================== Com token JWT ativo (filtro de segurança ligado) ===================== */

	private MockMvc mvcComSeguranca() {
		SecurityContextHolder.clearContext();
		return webAppContextSetup(context).apply(springSecurity()).build();
	}

	private String tokenDe(MockMvc mvc, Usuario usuario) throws Exception {
		entityManager.clear();
		String json = mvc.perform(post("/api/usuario/login").contentType(MediaType.APPLICATION_JSON)
						.content(objectMapper.objetoParaJson(mapa("login", usuario.getLogin(), "senha", SENHA_PADRAO))))
				.andExpect(status().isOk())
				.andReturn().getResponse().getContentAsString();
		return JsonPath.read(json, "$.token");
	}

	private ResultActions postComToken(MockMvc mvc, String url, Object body, String token) throws Exception {
		var request = post(url).contentType(MediaType.APPLICATION_JSON).content(objectMapper.objetoParaJson(body));
		if (token != null) {
			request.header(HttpHeaders.AUTHORIZATION, "Bearer " + token);
		}
		return mvc.perform(request);
	}

	private ResultActions deleteComToken(MockMvc mvc, String url, String token) throws Exception {
		var request = delete(url);
		if (token != null) {
			request.header(HttpHeaders.AUTHORIZATION, "Bearer " + token);
		}
		return mvc.perform(request);
	}

	@Test
	public void semTokenNaoAcessaEndpointsDeRole() throws Exception {
		MockMvc mvc = mvcComSeguranca();
		Role role = roleAvulso();

		postComToken(mvc, "/api/role/salvar", mapa("acesso", "ROLE_SEM_TOKEN"), null)
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.message").value(MSG_NAO_AUTENTICADO));

		postComToken(mvc, "/api/role/atualizar", mapa("id", role.getId(), "acesso", "ROLE_SEM_TOKEN"), null)
				.andExpect(status().isUnauthorized());

		deleteComToken(mvc, "/api/role/deletarPorId/" + role.getId(), null)
				.andExpect(status().isUnauthorized());

		mvc.perform(get("/api/role/listar"))
				.andExpect(status().isUnauthorized());
	}

	@Test
	public void tokenDeSuperAdminCadastraAtualizaEExcluiRole() throws Exception {
		MockMvc mvc = mvcComSeguranca();
		String token = tokenDe(mvc, criarUsuario("ROLE_SUPER_ADMIN"));
		String acesso = "ROLE_JWT_" + sufixo().toUpperCase();
		String novoAcesso = acesso + "_NOVO";

		Number id = JsonPath.read(postComToken(mvc, "/api/role/salvar", mapa("acesso", acesso), token)
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.acesso").value(acesso))
				.andReturn().getResponse().getContentAsString(), "$.id");

		postComToken(mvc, "/api/role/atualizar", mapa("id", id, "acesso", novoAcesso), token)
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.acesso").value(novoAcesso));

		deleteComToken(mvc, "/api/role/deletarPorId/" + id, token)
				.andExpect(status().isOk());

		assertFalse(roleRepository.buscarPorAcessoExato(novoAcesso).isPresent());
	}

	@Test
	public void tokenDeAdminDaEmpresaRecebe403NosEndpointsDeRole() throws Exception {
		MockMvc mvc = mvcComSeguranca();
		String token = tokenDe(mvc, criarUsuario("ROLE_ADMIN"));
		Role role = roleAvulso();

		postComToken(mvc, "/api/role/salvar", mapa("acesso", "ROLE_INVASAO_" + sufixo().toUpperCase()), token)
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.message").value(MSG_SEM_PERMISSAO));

		postComToken(mvc, "/api/role/atualizar", mapa("id", role.getId(), "acesso", "ROLE_INVASAO_" + sufixo().toUpperCase()), token)
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.message").value(MSG_SEM_PERMISSAO));

		deleteComToken(mvc, "/api/role/deletarPorId/" + role.getId(), token)
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.message").value(MSG_SEM_PERMISSAO));

		assertTrue(roleRepository.buscarPorAcessoExato(role.getAcesso()).isPresent());
	}

	@Test
	public void tokenDeUsuarioComumListaMasNaoAlteraRoles() throws Exception {
		MockMvc mvc = mvcComSeguranca();
		String token = tokenDe(mvc, criarUsuario("ROLE_USER"));
		Role role = roleAvulso();

		mvc.perform(get("/api/role/listar").header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[?(@.acesso == 'ROLE_USER')]").exists());

		deleteComToken(mvc, "/api/role/deletarPorId/" + role.getId(), token)
				.andExpect(status().isForbidden());

		assertTrue(roleRepository.buscarPorAcessoExato(role.getAcesso()).isPresent());
	}
}
