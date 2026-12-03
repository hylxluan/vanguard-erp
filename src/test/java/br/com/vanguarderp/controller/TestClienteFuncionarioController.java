package br.com.vanguarderp.controller;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;

import br.com.vanguarderp.enums.TipoClienteFuncionario;
import br.com.vanguarderp.model.ClienteFuncionario;
import br.com.vanguarderp.model.Pessoa;

public class TestClienteFuncionarioController extends BaseControllerTest {

	private static final String URL = "/api/clienteFuncionario";

	@Test
	public void cadastrarRetorna200SemUsuarioVinculado() throws Exception {
		Pessoa pessoa = criarPessoa("Cliente Novo");

		postJson(URL + "/cadastrar", mapa("pessoaId", pessoa.getId(), "tipoClienteFuncionario", "CLIENTE"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.id").isNumber())
				.andExpect(jsonPath("$.pessoaNome").value("Cliente Novo"))
				.andExpect(jsonPath("$.tipoClienteFuncionario").value("CLIENTE"))
				.andExpect(jsonPath("$.usuarioId").doesNotExist())
				.andExpect(jsonPath("$.empresaId").value(EMPRESA_ID));
	}

	@Test
	public void cadastrarPessoaJaVinculadaRetorna400() throws Exception {
		Pessoa pessoa = criarPessoa("Cliente Repetido");
		criarClienteFuncionario(pessoa, TipoClienteFuncionario.CLIENTE);

		postJson(URL + "/cadastrar", mapa("pessoaId", pessoa.getId(), "tipoClienteFuncionario", "FUNCIONARIO"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Esta pessoa já está cadastrada como cliente/funcionário."));
	}

	@Test
	public void cadastrarPessoaInexistenteRetorna400() throws Exception {
		postJson(URL + "/cadastrar", mapa("pessoaId", ID_INEXISTENTE, "tipoClienteFuncionario", "CLIENTE"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Pessoa não encontrada para a empresa logada."));
	}

	@Test
	public void cadastrarSemTipoRetorna400() throws Exception {
		Pessoa pessoa = criarPessoa("Cliente Sem Tipo");

		postJson(URL + "/cadastrar", mapa("pessoaId", pessoa.getId()))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Informe o tipo de relação da pessoa!"));
	}

	@Test
	public void atualizarTipoRetorna200() throws Exception {
		ClienteFuncionario cf = criarClienteFuncionario(criarPessoa("Vira Prestador"), TipoClienteFuncionario.CLIENTE);

		postJson(URL + "/atualizar", mapa("id", cf.getId(), "pessoaId", cf.getPessoa().getId(), "tipoClienteFuncionario", "PRESTADOR_SERVICO"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.tipoClienteFuncionario").value("PRESTADOR_SERVICO"));
	}

	@Test
	public void atualizarParaPessoaDeOutroVinculoRetorna400() throws Exception {
		ClienteFuncionario a = criarClienteFuncionario(criarPessoa("Pessoa A"), TipoClienteFuncionario.CLIENTE);
		ClienteFuncionario b = criarClienteFuncionario(criarPessoa("Pessoa B"), TipoClienteFuncionario.CLIENTE);

		postJson(URL + "/atualizar", mapa("id", b.getId(), "pessoaId", a.getPessoa().getId(), "tipoClienteFuncionario", "CLIENTE"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Esta pessoa já está vinculada a outro cliente/funcionário."));
	}

	@Test
	public void atualizarSemIdRetorna400() throws Exception {
		postJson(URL + "/atualizar", mapa("pessoaId", 1, "tipoClienteFuncionario", "CLIENTE"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Informe o id do cliente/funcionário que será atualizado."));
	}

	@Test
	public void listarEBuscarPorNomeDaPessoa() throws Exception {
		String s = sufixo();
		ClienteFuncionario cf = criarClienteFuncionario(criarPessoa("Fornecedor Ágil " + s), TipoClienteFuncionario.PRESTADOR_SERVICO);

		getUrl(URL + "/listar")
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[?(@.id == " + cf.getId() + ")].pessoaNome").value("Fornecedor Ágil " + s));

		getUrl(URL + "/buscarPorNome", "nome", "AGIL " + s)
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(1))
				.andExpect(jsonPath("$[0].id").value(cf.getId()));
	}

	@Test
	public void paginadoOrdenaPorNomeDaPessoa() throws Exception {
		criarClienteFuncionario(criarPessoa("AAAA Primeiro"), TipoClienteFuncionario.CLIENTE);

		getUrl(URL + "/paginado", "sort", "pessoa", "direction", "asc", "size", "1")
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[0].pessoaNome").value("AAAA Primeiro"));
	}

	@Test
	public void paginadoSortInvalidoRetorna400() throws Exception {
		getUrl(URL + "/paginado", "sort", "usuario")
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Campo de ordenação inválido: usuario. Use: id, tipo ou pessoa."));
	}

	@Test
	public void buscarPorIdETotal() throws Exception {
		long antes = clienteFuncionarioRepository.total(EMPRESA_ID);
		ClienteFuncionario cf = criarClienteFuncionario(criarPessoa("Cliente Total"), TipoClienteFuncionario.CLIENTE);

		getUrl(URL + "/buscarPorId/" + cf.getId())
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.pessoaId").value(cf.getPessoa().getId()));

		getUrl(URL + "/total")
				.andExpect(status().isOk())
				.andExpect(jsonPath("$").value(antes + 1));
	}

	@Test
	public void deletarSemUsuarioComoAdminRetorna200() throws Exception {
		ClienteFuncionario cf = criarClienteFuncionario(criarPessoa("Cliente Deletar"), TipoClienteFuncionario.CLIENTE);

		deleteUrl(URL + "/deletarPorId/" + cf.getId())
				.andExpect(status().isOk());

		assertFalse(clienteFuncionarioRepository.existePorId(cf.getId(), EMPRESA_ID));
	}

	@Test
	public void deletarComUsuarioVinculadoRetorna400() throws Exception {
		Long idClienteFuncionario = usuarioComum().getClienteFuncionario().getId();

		deleteUrl(URL + "/deletarPorId/" + idClienteFuncionario)
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Este cliente/funcionário possui usuário de acesso vinculado. Delete o usuário antes."));
	}

	@Test
	public void deletarComoUsuarioComumRetorna403() throws Exception {
		ClienteFuncionario cf = criarClienteFuncionario(criarPessoa("Cliente Protegido"), TipoClienteFuncionario.CLIENTE);
		autenticarComoUsuarioComum();

		deleteUrl(URL + "/deletarPorId/" + cf.getId())
				.andExpect(status().isForbidden());
	}
}
