package br.com.vanguarderp.controller;

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.util.Map;

import org.junit.jupiter.api.Test;

import br.com.vanguarderp.enums.TipoClienteFuncionario;
import br.com.vanguarderp.model.Pessoa;

public class TestPessoaController extends BaseControllerTest {

	private static final String URL = "/api/pessoa";

	private Map<String, Object> pessoaValida() {
		String s = sufixo();
		return mapa("nome", "Pessoa Nova " + s, "telefone", "(81) 91111-2222", "cpf", cpfValido(),
				"email", "nova." + s + "@vanguard.test", "tipoPessoa", "PF", "cep", "50000-000",
				"logradouro", "Rua A, 10", "bairro", "Boa Vista", "estado", "PE", "cidade", "Recife", "pais", "Brasil");
	}

	/* ---------- cadastrar ---------- */

	@Test
	public void cadastrarPessoaFisicaRetorna200ComDefaults() throws Exception {
		Map<String, Object> body = pessoaValida();

		postJson(URL + "/cadastrar", body)
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.id").isNumber())
				.andExpect(jsonPath("$.nome").value(body.get("nome")))
				.andExpect(jsonPath("$.tipoPessoa").value("PF"))
				.andExpect(jsonPath("$.ativo").value(true))
				.andExpect(jsonPath("$.dataCadastro").value(LocalDate.now().toString()))
				.andExpect(jsonPath("$.empresaId").value(EMPRESA_ID));
	}

	@Test
	public void cadastrarSemCamposObrigatoriosRetorna400() throws Exception {
		postJson(URL + "/cadastrar", "{}")
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message", containsString("Nome da pessoa deve ser informado!")))
				.andExpect(jsonPath("$.message", containsString("CPF deve ser informado!")));
	}

	@Test
	public void cadastrarEmailInvalidoRetorna400() throws Exception {
		Map<String, Object> body = pessoaValida();
		body.put("email", "nao-e-email");

		postJson(URL + "/cadastrar", body)
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Informe o Email corretamente!"));
	}

	@Test
	public void cadastrarCpfInvalidoRetorna400() throws Exception {
		Map<String, Object> body = pessoaValida();
		body.put("cpf", "111.222.333-44");

		postJson(URL + "/cadastrar", body)
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Informe o CPF corretamente!"));
	}

	@Test
	public void cadastrarTipoPessoaInexistenteRetorna400() throws Exception {
		Map<String, Object> body = pessoaValida();
		body.put("tipoPessoa", "XX");

		postJson(URL + "/cadastrar", body)
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("O JSON da requisição está malformado ou possui valores com tipo inválido."));
	}

	@Test
	public void cadastrarCpfDuplicadoRetorna400() throws Exception {
		Pessoa existente = criarPessoa("Pessoa Existente");
		Map<String, Object> body = pessoaValida();
		body.put("cpf", existente.getCpf());

		postJson(URL + "/cadastrar", body)
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Já existe uma pessoa cadastrada com este CPF."));
	}

	@Test
	public void cadastrarEmailDuplicadoIgnorandoCaixaRetorna400() throws Exception {
		Pessoa existente = criarPessoa("Pessoa Existente");
		Map<String, Object> body = pessoaValida();
		body.put("email", existente.getEmail().toUpperCase());

		postJson(URL + "/cadastrar", body)
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Já existe uma pessoa cadastrada com este e-mail."));
	}

	@Test
	public void cadastrarPessoaJuridicaSemCnpjRetorna400() throws Exception {
		Map<String, Object> body = pessoaValida();
		body.put("tipoPessoa", "PJ");
		body.put("razaoSocial", "Empresa Teste LTDA");

		postJson(URL + "/cadastrar", body)
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("CNPJ deve ser informado para pessoa jurídica."));
	}

	@Test
	public void cadastrarPessoaJuridicaCompletaRetorna200() throws Exception {
		Map<String, Object> body = pessoaValida();
		body.put("tipoPessoa", "PJ");
		body.put("razaoSocial", "Empresa Teste LTDA");
		body.put("cnpj", cnpjValido());

		postJson(URL + "/cadastrar", body)
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.tipoPessoa").value("PJ"))
				.andExpect(jsonPath("$.cnpj").value(body.get("cnpj")));
	}

	/* cnpj/inscrição têm unique constraint: string vazia precisa virar null para não colidir entre pessoas físicas */
	@Test
	public void cadastrarDuasPessoasComCnpjVazioNaoColide() throws Exception {
		Map<String, Object> a = pessoaValida();
		a.put("cnpj", "");
		a.put("inscricaoEstadual", " ");
		Map<String, Object> b = pessoaValida();
		b.put("cnpj", "");
		b.put("inscricaoEstadual", " ");

		postJson(URL + "/cadastrar", a).andExpect(status().isOk()).andExpect(jsonPath("$.cnpj").doesNotExist());
		postJson(URL + "/cadastrar", b).andExpect(status().isOk());
	}

	/* ---------- atualizar ---------- */

	@Test
	public void atualizarRetorna200() throws Exception {
		Pessoa pessoa = criarPessoa("Pessoa Antiga");
		Map<String, Object> body = pessoaValida();
		body.put("id", pessoa.getId());
		body.put("cpf", pessoa.getCpf());
		body.put("nome", "Pessoa Atualizada");
		body.put("ativo", false);

		postJson(URL + "/atualizar", body)
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.id").value(pessoa.getId()))
				.andExpect(jsonPath("$.nome").value("Pessoa Atualizada"))
				.andExpect(jsonPath("$.ativo").value(false));
	}

	@Test
	public void atualizarComCpfDeOutraPessoaRetorna400() throws Exception {
		Pessoa a = criarPessoa("Pessoa A");
		Pessoa b = criarPessoa("Pessoa B");
		Map<String, Object> body = pessoaValida();
		body.put("id", b.getId());
		body.put("cpf", a.getCpf());

		postJson(URL + "/atualizar", body)
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Já existe uma pessoa cadastrada com este CPF."));
	}

	@Test
	public void atualizarSemIdRetorna400() throws Exception {
		postJson(URL + "/atualizar", pessoaValida())
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Informe o id da pessoa que será atualizada."));
	}

	@Test
	public void atualizarIdInexistenteRetorna400() throws Exception {
		Map<String, Object> body = pessoaValida();
		body.put("id", ID_INEXISTENTE);

		postJson(URL + "/atualizar", body)
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Pessoa não encontrada para a empresa logada."));
	}

	/* ---------- consultas ---------- */

	@Test
	public void listarContemPessoaCriada() throws Exception {
		Pessoa pessoa = criarPessoa("Pessoa Listar " + sufixo());

		getUrl(URL + "/listar")
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[?(@.id == " + pessoa.getId() + ")].nome").value(pessoa.getNome()));
	}

	@Test
	public void paginadoPadraoTrazAUltimaPessoaPrimeiro() throws Exception {
		Pessoa pessoa = criarPessoa("Pessoa Paginado");

		getUrl(URL + "/paginado", "size", "1")
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(1))
				.andExpect(jsonPath("$[0].id").value(pessoa.getId()));
	}

	@Test
	public void paginadoCampoOrdenacaoInvalidoRetorna400() throws Exception {
		getUrl(URL + "/paginado", "sort", "senha")
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Campo de ordenação inválido: senha. Use: id, nome, cpf, email, tipoPessoa ou dataCadastro."));
	}

	@Test
	public void paginadoTamanhoAcimaDoMaximoRetorna400() throws Exception {
		getUrl(URL + "/paginado", "size", "101")
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("O tamanho da página deve estar entre 1 e 100."));
	}

	@Test
	public void buscarPorIdExistenteRetorna200() throws Exception {
		Pessoa pessoa = criarPessoa("Pessoa Buscar");

		getUrl(URL + "/buscarPorId/" + pessoa.getId())
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.cpf").value(pessoa.getCpf()));
	}

	@Test
	public void buscarPorIdInexistenteRetorna400() throws Exception {
		getUrl(URL + "/buscarPorId/" + ID_INEXISTENTE)
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Pessoa não encontrada para a empresa logada."));
	}

	@Test
	public void buscarPorNomeIgnoraCaixaEAcento() throws Exception {
		String s = sufixo();
		Pessoa pessoa = criarPessoa("José Antônio " + s);

		getUrl(URL + "/buscarPorNome", "nome", "jose antonio " + s)
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(1))
				.andExpect(jsonPath("$[0].id").value(pessoa.getId()));
	}

	@Test
	public void totalContaPessoasDaEmpresa() throws Exception {
		long antes = pessoaRepository.total(EMPRESA_ID);
		criarPessoa("Pessoa Total");

		getUrl(URL + "/total")
				.andExpect(status().isOk())
				.andExpect(jsonPath("$").value(antes + 1));
	}

	/* ---------- deletar ---------- */

	@Test
	public void deletarComoAdminRetorna200() throws Exception {
		Pessoa pessoa = criarPessoa("Pessoa Deletar");

		deleteUrl(URL + "/deletarPorId/" + pessoa.getId())
				.andExpect(status().isOk());

		assertFalse(pessoaRepository.existePorId(pessoa.getId(), EMPRESA_ID));
	}

	@Test
	public void deletarComoUsuarioComumRetorna403() throws Exception {
		Pessoa pessoa = criarPessoa("Pessoa Protegida");
		autenticarComoUsuarioComum();

		deleteUrl(URL + "/deletarPorId/" + pessoa.getId())
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.message").value("Usuário autenticado, mas não possui acesso a determinado recurso!"));

		assertTrue(pessoaRepository.existePorId(pessoa.getId(), EMPRESA_ID));
	}

	@Test
	public void deletarPessoaVinculadaAClienteFuncionarioRetorna400() throws Exception {
		Pessoa pessoa = criarPessoa("Pessoa Vinculada");
		criarClienteFuncionario(pessoa, TipoClienteFuncionario.CLIENTE);

		deleteUrl(URL + "/deletarPorId/" + pessoa.getId())
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Esta pessoa está vinculada a um cliente/funcionário. Remova o vínculo antes de deletar."));
	}

	@Test
	public void deletarPessoaDaPropriaEmpresaRetorna400() throws Exception {
		Long idPessoaEmpresa = empresa().getPessoa().getId();

		deleteUrl(URL + "/deletarPorId/" + idPessoaEmpresa)
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Esta pessoa é o cadastro da própria empresa e não pode ser deletada."));
	}

	@Test
	public void deletarInexistenteRetorna400() throws Exception {
		deleteUrl(URL + "/deletarPorId/" + ID_INEXISTENTE)
				.andExpect(status().isBadRequest());
	}
}
