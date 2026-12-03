package br.com.vanguarderp.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.setup.MockMvcBuilders.webAppContextSetup;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.Date;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.web.context.WebApplicationContext;

import com.jayway.jsonpath.JsonPath;

import br.com.vanguarderp.model.Categoria;
import br.com.vanguarderp.model.Empresa;
import br.com.vanguarderp.model.Pessoa;
import br.com.vanguarderp.model.RoleUsuario;
import br.com.vanguarderp.model.Usuario;
import br.com.vanguarderp.service.JwtService;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;

/**
 * Testes com a cadeia de filtros do Spring Security LIGADA (JwtFilter + SecurityConfig),
 * diferente dos outros testes de controller. Faz login de verdade, usa o JWT devolvido e
 * confere autenticação, validação do token, perfil de acesso e isolamento entre empresas.
 * Continua no PostgreSQL real com rollback no final de cada teste (inclusive o access_token gravado no login).
 */
public class TestSegurancaJwt extends BaseControllerTest {

	private static final String MSG_NAO_AUTENTICADO = "Usuário não autenticado ou token inválido!";
	private static final String MSG_SEM_PERMISSAO = "Usuário autenticado, mas não possui acesso a determinado recurso!";

	@Autowired
	private WebApplicationContext context;

	@Autowired
	private JwtService jwtService;

	@Value("${jwt.secret}")
	private String secret;

	@Value("${jwt.issuer}")
	private String issuer;

	private MockMvc mvc;

	/* Admin criado no próprio teste (senha conhecida), sem depender da senha do usuário 1 do banco local */
	private Usuario admin;

	private Usuario admin() {
		if (admin == null) {
			admin = criarUsuario("ROLE_ADMIN");
		}
		return admin;
	}

	private String loginAdmin() {
		return admin().getLogin();
	}

	/* Aqui ninguém entra "logado" pelo SecurityContext: a autenticação tem que vir do token */
	@Override
	@BeforeEach
	public void autenticarAdminPorPadrao() {
		SecurityContextHolder.clearContext();
		mvc = webAppContextSetup(context).apply(springSecurity()).build();
	}

	private ResultActions fazerLogin(String login, String senha) throws Exception {
		return mvc.perform(post("/api/usuario/login").contentType(MediaType.APPLICATION_JSON)
				.content(objectMapper.objetoParaJson(mapa("login", login, "senha", senha))));
	}

	private String token(String login, String senha) throws Exception {
		String json = fazerLogin(login, senha).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
		return JsonPath.read(json, "$.token");
	}

	private ResultActions getComToken(String url, String token) throws Exception {
		return mvc.perform(get(url).header(HttpHeaders.AUTHORIZATION, "Bearer " + token));
	}

	private ResultActions deleteComToken(String url, String token) throws Exception {
		return mvc.perform(delete(url).header(HttpHeaders.AUTHORIZATION, "Bearer " + token));
	}

	private String tokenAssinado(byte[] chave, Date emissao, Date expiracao) {
		return Jwts.builder()
				.subject(loginAdmin())
				.claim("usuarioId", admin().getId())
				.claim("empresaId", EMPRESA_ID)
				.issuedAt(emissao)
				.expiration(expiracao)
				.issuer(issuer)
				.signWith(Keys.hmacShaKeyFor(chave))
				.compact();
	}

	/* ---------- login ---------- */

	@Test
	public void loginGeraTokenComClaimsDoUsuarioEEmpresa() throws Exception {
		String token = token(loginAdmin(), SENHA_PADRAO);

		assertEquals(admin().getId(), jwtService.extrairUsuarioId(token));
		assertEquals(EMPRESA_ID, jwtService.extrairEmpresaId(token));
		assertEquals(loginAdmin(), jwtService.extrairLogin(token));
		assertEquals(issuer, jwtService.getIssuer(token));
	}

	@Test
	public void loginSenhaErradaRetorna401() throws Exception {
		fazerLogin(loginAdmin(), "senha errada")
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.message").value("Senha inválida"));
	}

	@Test
	public void loginUsuarioInexistenteRetorna401() throws Exception {
		fazerLogin("ninguem." + sufixo() + "@vanguard.test", SENHA_PADRAO)
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.message").value("Usuário não encontrado"));
	}

	@Test
	public void loginSemCredenciaisRetorna400() throws Exception {
		fazerLogin("", "")
				.andExpect(status().isBadRequest());
	}

	@Test
	public void loginUsuarioBloqueadoRetorna403() throws Exception {
		Usuario usuario = criarUsuario("ROLE_USER");
		usuario.setLiberado(false);
		usuarioRepository.saveAndFlush(usuario);

		fazerLogin(usuario.getLogin(), SENHA_PADRAO)
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.message").value("Usuário está bloqueado ou inativo!"));
	}

	/* ---------- validação do token ---------- */

	@Test
	public void rotaProtegidaSemTokenRetorna401() throws Exception {
		mvc.perform(get("/api/produto/listar"))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.message").value(MSG_NAO_AUTENTICADO));
	}

	@Test
	public void headerSemBearerRetorna401() throws Exception {
		mvc.perform(get("/api/produto/listar").header(HttpHeaders.AUTHORIZATION, "Basic YWRtaW46YWRtaW4="))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.message").value(MSG_NAO_AUTENTICADO));
	}

	@Test
	public void tokenMalformadoRetorna401() throws Exception {
		getComToken("/api/produto/listar", "isso.nao.eh-um-jwt")
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.message").value("Token inválido ou expirado"));
	}

	@Test
	public void tokenAssinadoComOutraChaveRetorna401() throws Exception {
		byte[] outraChave = "uma-chave-qualquer-que-nao-eh-a-do-servidor-123456".getBytes(StandardCharsets.ISO_8859_1);
		String falso = tokenAssinado(outraChave, new Date(), new Date(System.currentTimeMillis() + 3600000));

		getComToken("/api/produto/listar", falso)
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.message").value("Token inválido ou expirado"));
	}

	@Test
	public void tokenExpiradoRetorna401() throws Exception {
		long agora = System.currentTimeMillis();
		String expirado = tokenAssinado(secret.getBytes(StandardCharsets.ISO_8859_1),
				new Date(agora - 7200000), new Date(agora - 3600000));

		getComToken("/api/produto/listar", expirado)
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.message").value("Token inválido ou expirado"));
	}

	/* Assinatura válida mas não é o token salvo no último login (ex.: token forjado com a chave vazada ou de sessão antiga) */
	@Test
	public void tokenValidoQueNaoEhOUltimoLoginRetorna401() throws Exception {
		token(loginAdmin(), SENHA_PADRAO);
		String outro = tokenAssinado(secret.getBytes(StandardCharsets.ISO_8859_1),
				new Date(System.currentTimeMillis() - 5000), new Date(System.currentTimeMillis() + 3600000));

		getComToken("/api/produto/listar", outro)
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.message").value("Token não é mais válido. Foi feito um novo login com este usuário."));
	}

	@Test
	public void novoLoginInvalidaOTokenAnterior() throws Exception {
		String primeiro = token(loginAdmin(), SENHA_PADRAO);
		/* o iat do JWT tem precisão de segundos: sem a espera os dois tokens sairiam idênticos */
		Thread.sleep(1100);
		String segundo = token(loginAdmin(), SENHA_PADRAO);
		assertNotEquals(primeiro, segundo);

		getComToken("/api/produto/listar", primeiro)
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.message").value("Token não é mais válido. Foi feito um novo login com este usuário."));

		getComToken("/api/produto/listar", segundo)
				.andExpect(status().isOk());
	}

	/* ---------- perfil de acesso ---------- */

	@Test
	public void adminComTokenAcessaRotasComunsEDeAdmin() throws Exception {
		String token = token(loginAdmin(), SENHA_PADRAO);

		getComToken("/api/empresa/logada", token)
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.id").value(EMPRESA_ID));

		getComToken("/api/roleUsuario/listarPorUsuario/" + admin().getId(), token)
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[?(@.acesso == 'ROLE_ADMIN')]").exists());

		/* passou da autorização e chegou na regra de negócio */
		deleteComToken("/api/produto/deletarPorId/" + ID_INEXISTENTE, token)
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Produto não encontrado para a empresa logada, portanto não pode ser deletado."));
	}

	@Test
	public void usuarioComumAcessaRotaComumMasNaoAsDeAdmin() throws Exception {
		Usuario usuario = criarUsuario("ROLE_USER");
		String token = token(usuario.getLogin(), SENHA_PADRAO);

		getComToken("/api/produto/listar", token).andExpect(status().isOk());
		getComToken("/api/pedido/listar", token).andExpect(status().isOk());
		getComToken("/api/chamado/listar", token).andExpect(status().isOk());

		deleteComToken("/api/produto/deletarPorId/" + ID_INEXISTENTE, token)
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.message").value(MSG_SEM_PERMISSAO));

		getComToken("/api/roleUsuario/listarPorUsuario/" + usuario.getId(), token)
				.andExpect(status().isForbidden());

		/* regra por URL do SecurityConfig: /api/admin/** exige ROLE_ADMIN */
		getComToken("/api/admin/qualquer", token)
				.andExpect(status().isForbidden());
	}

	/* Perfis são relidos do banco a cada requisição: promover o usuário vale sem precisar de novo login */
	@Test
	public void perfilConcedidoValeNaProximaRequisicaoComOMesmoToken() throws Exception {
		Usuario usuario = criarUsuario("ROLE_USER");
		Long idUsuario = usuario.getId();
		String token = token(usuario.getLogin(), SENHA_PADRAO);

		deleteComToken("/api/produto/deletarPorId/" + ID_INEXISTENTE, token)
				.andExpect(status().isForbidden());

		RoleUsuario admin = new RoleUsuario();
		admin.setUsuario(usuarioRepository.buscarPorId(idUsuario, EMPRESA_ID).orElseThrow());
		admin.setAcesso(roleRepository.buscaPorAcesso("ROLE_ADMIN").get(0));
		roleUsuarioRepository.saveAndFlush(admin);
		entityManager.clear();

		deleteComToken("/api/produto/deletarPorId/" + ID_INEXISTENTE, token)
				.andExpect(status().isBadRequest());
	}

	@Test
	public void usuarioBloqueadoDepoisDoLoginPerdeOAcesso() throws Exception {
		Usuario usuario = criarUsuario("ROLE_USER");
		Long idUsuario = usuario.getId();
		String token = token(usuario.getLogin(), SENHA_PADRAO);

		getComToken("/api/produto/listar", token).andExpect(status().isOk());

		Usuario recarregado = usuarioRepository.buscarPorId(idUsuario, EMPRESA_ID).orElseThrow();
		recarregado.setLiberado(false);
		usuarioRepository.saveAndFlush(recarregado);

		getComToken("/api/produto/listar", token)
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.message").value("Usuário está bloqueado ou inativo!"));
	}

	/* ---------- multiempresa ---------- */

	@Test
	public void dadosDeOutraEmpresaNaoSaoVisiveisNemAlteraveis() throws Exception {
		Pessoa pessoaEmpresa2 = criarPessoa("Empresa Dois LTDA " + sufixo());
		Empresa empresa2 = new Empresa();
		empresa2.setPessoa(pessoaEmpresa2);
		empresa2.setPlano(empresa().getPlano());
		empresa2.setLogoMarca("logo2.png");
		empresa2.setVigenciaPlano(LocalDate.now().plusYears(1));
		empresa2 = empresaRepository.saveAndFlush(empresa2);

		Categoria categoriaEmpresa2 = new Categoria();
		categoriaEmpresa2.setNome("Categoria Secreta " + sufixo());
		categoriaEmpresa2.setEmpresa(empresa2);
		Long idCategoria2 = categoriaRepository.saveAndFlush(categoriaEmpresa2).getId();
		Long idProduto2 = criarProduto("Produto Secreto " + sufixo(), 10, 10, categoriaEmpresa2).getId();

		String token = token(loginAdmin(), SENHA_PADRAO);

		getComToken("/api/categoria/buscarPorId/" + idCategoria2, token)
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Categoria não encontrada para a empresa logada."));

		getComToken("/api/categoria/listar", token)
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[?(@.id == " + idCategoria2 + ")]").doesNotExist());

		getComToken("/api/produto/buscarPorId/" + idProduto2, token)
				.andExpect(status().isBadRequest());

		deleteComToken("/api/produto/deletarPorId/" + idProduto2, token)
				.andExpect(status().isBadRequest());

		/* também não dá para usar a categoria da outra empresa num produto novo */
		mvc.perform(post("/api/produto/cadastrar").header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
						.contentType(MediaType.APPLICATION_JSON)
						.content(objectMapper.objetoParaJson(mapa("nome", "Produto Invasor " + sufixo(), "imagem", "x.png",
								"unidadeMedida", "UNIDADE", "preco", 1, "estoque", 1, "estoqueMin", 1,
								"codigoBarra", "INV" + sufixo(), "categoriaId", idCategoria2))))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Categoria não encontrada para a empresa logada."));
	}
}
