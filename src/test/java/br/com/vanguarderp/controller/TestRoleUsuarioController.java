package br.com.vanguarderp.controller;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;

import br.com.vanguarderp.model.Pessoa;
import br.com.vanguarderp.model.Usuario;
import br.com.vanguarderp.enums.TipoClienteFuncionario;

public class TestRoleUsuarioController extends BaseControllerTest {

	private static final String URL = "/api/roleUsuario";

	private Long idRole(String acesso) {
		return role(acesso).getId();
	}

	private boolean usuarioTemPerfil(Long idUsuario, String acesso) {
		return roleUsuarioRepository.existePorUsuarioERole(idUsuario, idRole(acesso), EMPRESA_ID);
	}

	@Test
	public void listarPerfisDoUsuario() throws Exception {
		getUrl(URL + "/listarPorUsuario/" + usuarioComum().getId())
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(1))
				.andExpect(jsonPath("$[0].acesso").value("ROLE_USER"))
				.andExpect(jsonPath("$[0].login").value(usuarioComum().getLogin()));
	}

	@Test
	public void promoverUsuarioAAdmin() throws Exception {
		Long idUsuario = usuarioComum().getId();

		postJson(URL + "/adicionar", mapa("usuarioId", idUsuario, "roleId", idRole("ROLE_ADMIN")))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.acesso").value("ROLE_ADMIN"));

		assertTrue(usuarioTemPerfil(idUsuario, "ROLE_ADMIN"));
	}

	@Test
	public void adicionarPerfilRepetidoRetorna400() throws Exception {
		postJson(URL + "/adicionar", mapa("usuarioId", usuarioComum().getId(), "roleId", idRole("ROLE_USER")))
				.andExpect(status().isBadRequest());
	}

	@Test
	public void adicionarParaUsuarioOuPerfilInexistenteRetorna400() throws Exception {
		postJson(URL + "/adicionar", mapa("usuarioId", ID_INEXISTENTE, "roleId", idRole("ROLE_USER")))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Usuário não encontrado para a empresa logada."));

		postJson(URL + "/adicionar", mapa("usuarioId", usuarioComum().getId(), "roleId", ID_INEXISTENTE))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Perfil de acesso não encontrado."));
	}

	@Test
	public void adicionarSemCamposRetorna400() throws Exception {
		postJson(URL + "/adicionar", "{}")
				.andExpect(status().isBadRequest());
	}

	@Test
	public void removerPerfilRetorna200() throws Exception {
		Usuario usuario = criarUsuario("ROLE_ADMIN");
		postJson(URL + "/adicionar", mapa("usuarioId", usuario.getId(), "roleId", idRole("ROLE_USER"))).andExpect(status().isOk());

		deleteUrl(URL + "/remover?usuarioId=" + usuario.getId() + "&roleId=" + idRole("ROLE_ADMIN"))
				.andExpect(status().isOk());

		assertFalse(usuarioTemPerfil(usuario.getId(), "ROLE_ADMIN"));
		assertTrue(usuarioTemPerfil(usuario.getId(), "ROLE_USER"));
	}

	@Test
	public void removerUltimoPerfilRetorna400() throws Exception {
		deleteUrl(URL + "/remover?usuarioId=" + usuarioComum().getId() + "&roleId=" + idRole("ROLE_USER"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("O usuário deve ter pelo menos um perfil de acesso."));
	}

	@Test
	public void removerPerfilQueOUsuarioNaoTemRetorna400() throws Exception {
		deleteUrl(URL + "/remover?usuarioId=" + usuarioComum().getId() + "&roleId=" + idRole("ROLE_ADMIN"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("O usuário não possui o perfil ROLE_ADMIN."));
	}

	@Test
	public void adminNaoRemoveOProprioPerfilDeAdmin() throws Exception {
		deleteUrl(URL + "/remover?usuarioId=" + ADMIN_ID + "&roleId=" + idRole("ROLE_ADMIN"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Você não pode remover o seu próprio perfil de administrador."));
	}

	@Test
	public void usuarioComumNaoGerenciaPerfis() throws Exception {
		Long idUsuario = usuarioComum().getId();
		autenticarComoUsuarioComum();

		postJson(URL + "/adicionar", mapa("usuarioId", idUsuario, "roleId", idRole("ROLE_ADMIN")))
				.andExpect(status().isForbidden());

		getUrl(URL + "/listarPorUsuario/" + idUsuario)
				.andExpect(status().isForbidden());

		assertFalse(usuarioTemPerfil(idUsuario, "ROLE_ADMIN"));
	}

	@Test
	public void cadastrarPelaApiEDeletarUsuario() throws Exception {
		Pessoa pessoa = criarPessoa("Pessoa Usuario Api " + sufixo());
		criarClienteFuncionario(pessoa, TipoClienteFuncionario.FUNCIONARIO);

		Long idUsuario = idDaResposta(postJson("/api/usuario/cadastrar",
				mapa("login", "api." + sufixo() + "@vanguard.test", "senha", "senha123", "pessoaId", pessoa.getId()))
				.andExpect(status().isOk()));

		assertTrue(usuarioTemPerfil(idUsuario, "ROLE_USER"));

		deleteUrl("/api/usuario/deletarPorId/" + idUsuario)
				.andExpect(status().isOk());

		assertFalse(usuarioRepository.existePorId(idUsuario, EMPRESA_ID));
	}

	@Test
	public void deletarOProprioUsuarioRetorna400() throws Exception {
		deleteUrl("/api/usuario/deletarPorId/" + ADMIN_ID)
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Você não pode deletar o seu próprio usuário."));
	}

	@Test
	public void deletarUsuarioInexistenteRetorna400() throws Exception {
		deleteUrl("/api/usuario/deletarPorId/" + ID_INEXISTENTE)
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Usuário não encontrado para a empresa logada, portanto não pode ser deletado."));
	}

	@Test
	public void usuarioComumNaoDeletaUsuario() throws Exception {
		Usuario outro = criarUsuario("ROLE_USER");
		autenticarComoUsuarioComum();

		deleteUrl("/api/usuario/deletarPorId/" + outro.getId())
				.andExpect(status().isForbidden());

		assertTrue(usuarioRepository.existePorId(outro.getId(), EMPRESA_ID));
	}

	@Test
	public void adminDaEmpresaNaoConcedePerfilSuperAdmin() throws Exception {
		Long idUsuario = usuarioComum().getId();
		autenticarComo(criarUsuario("ROLE_ADMIN").getId());

		postJson(URL + "/adicionar", mapa("usuarioId", idUsuario, "roleId", idRole("ROLE_SUPER_ADMIN")))
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.message").value("Somente o administrador do sistema pode gerenciar o perfil ROLE_SUPER_ADMIN."));

		assertFalse(usuarioTemPerfil(idUsuario, "ROLE_SUPER_ADMIN"));
	}
}
