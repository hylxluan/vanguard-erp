package br.com.vanguarderp.controller;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;

public class TestEmpresaPlanoRoleController extends BaseControllerTest {

	@Test
	public void empresaLogadaRetornaDadosDoTenantDoUsuario() throws Exception {
		getUrl("/api/empresa/logada")
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.id").value(EMPRESA_ID))
				.andExpect(jsonPath("$.nome").value(empresa().getPessoa().getNome()))
				.andExpect(jsonPath("$.planoId").value(empresa().getPlano().getId()))
				.andExpect(jsonPath("$.bloqueio").value(false));
	}

	@Test
	public void usuarioComumTambemConsultaAEmpresaLogada() throws Exception {
		autenticarComoUsuarioComum();

		getUrl("/api/empresa/logada")
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.id").value(EMPRESA_ID));
	}

	@Test
	public void adminAtualizaLogoDaPropriaEmpresa() throws Exception {
		postJson("/api/empresa/atualizar", mapa("id", EMPRESA_ID, "logoMarca", "nova-logo.png"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.logoMarca").value("nova-logo.png"));
	}

	@Test
	public void atualizarOutraEmpresaRetorna403() throws Exception {
		postJson("/api/empresa/atualizar", mapa("id", 2, "logoMarca", "invasao.png"))
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.message").value("Só é permitido alterar os dados da própria empresa."));
	}

	@Test
	public void atualizarLogoVaziaRetorna400() throws Exception {
		postJson("/api/empresa/atualizar", mapa("logoMarca", ""))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("A logo marca deve ser informada!"));
	}

	@Test
	public void usuarioComumNaoAtualizaEmpresa() throws Exception {
		autenticarComoUsuarioComum();

		postJson("/api/empresa/atualizar", mapa("logoMarca", "x.png"))
				.andExpect(status().isForbidden());
	}

	@Test
	public void listarPlanos() throws Exception {
		getUrl("/api/plano/listar")
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[?(@.id == 1)].tipoPlano").value("FREE"));
	}

	@Test
	public void buscarPlanoPorIdENome() throws Exception {
		getUrl("/api/plano/buscarPorId/1")
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.nome").value("Plano Gratuito"));

		getUrl("/api/plano/buscarPorNome", "nome", "gratuito")
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[0].id").value(1));
	}

	@Test
	public void buscarPlanoInexistenteRetorna400() throws Exception {
		getUrl("/api/plano/buscarPorId/" + ID_INEXISTENTE)
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Plano não encontrado."));
	}

	@Test
	public void superAdminAlteraValorDoPlano() throws Exception {
		autenticarComo(criarUsuario("ROLE_SUPER_ADMIN").getId());

		postJson("/api/plano/alterarValor", mapa("idPlano", 2, "valorMensal", 79.9))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.id").value(2))
				.andExpect(jsonPath("$.valorMensal").value(79.9));
	}

	@Test
	public void adminDaEmpresaNaoAlteraValorDoPlano() throws Exception {
		autenticarComo(criarUsuario("ROLE_ADMIN").getId());

		postJson("/api/plano/alterarValor", mapa("idPlano", 2, "valorMensal", 79.9))
				.andExpect(status().isForbidden());
	}

	@Test
	public void usuarioComumNaoAlteraValorDoPlano() throws Exception {
		autenticarComoUsuarioComum();

		postJson("/api/plano/alterarValor", mapa("idPlano", 2, "valorMensal", 79.9))
				.andExpect(status().isForbidden());
	}

	@Test
	public void alterarValorForaDaFaixaRetorna400() throws Exception {
		autenticarComo(criarUsuario("ROLE_SUPER_ADMIN").getId());

		postJson("/api/plano/alterarValor", mapa("idPlano", 2, "valorMensal", 10))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("O valor mínimo mensal do plano deve ser de R$49,00 reais!"));
	}

	@Test
	public void alterarValorDePlanoInexistenteRetorna400() throws Exception {
		autenticarComo(criarUsuario("ROLE_SUPER_ADMIN").getId());

		postJson("/api/plano/alterarValor", mapa("idPlano", ID_INEXISTENTE, "valorMensal", 79.9))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Plano não encontrado."));
	}

	@Test
	public void listarPerfisDeAcesso() throws Exception {
		getUrl("/api/role/listar")
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[?(@.acesso == 'ROLE_ADMIN')]").exists())
				.andExpect(jsonPath("$[?(@.acesso == 'ROLE_USER')]").exists());
	}
}
