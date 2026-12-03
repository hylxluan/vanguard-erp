package br.com.vanguarderp.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import com.jayway.jsonpath.JsonPath;

import br.com.vanguarderp.context.TestSpringContext;
import br.com.vanguarderp.enums.FormaPagamento;
import br.com.vanguarderp.enums.PrioridadeChamado;
import br.com.vanguarderp.enums.StatusChamado;
import br.com.vanguarderp.enums.StatusPedido;
import br.com.vanguarderp.enums.TipoChamado;
import br.com.vanguarderp.enums.TipoClienteFuncionario;
import br.com.vanguarderp.enums.TipoPedido;
import br.com.vanguarderp.enums.TipoPessoa;
import br.com.vanguarderp.enums.UnidadeMedida;
import br.com.vanguarderp.model.Categoria;
import br.com.vanguarderp.model.Chamado;
import br.com.vanguarderp.model.ClienteFuncionario;
import br.com.vanguarderp.model.Empresa;
import br.com.vanguarderp.model.ItemPedido;
import br.com.vanguarderp.model.Mensagem;
import br.com.vanguarderp.model.Pedido;
import br.com.vanguarderp.model.Pessoa;
import br.com.vanguarderp.model.Produto;
import br.com.vanguarderp.model.RoleUsuario;
import br.com.vanguarderp.model.Usuario;
import br.com.vanguarderp.repository.CategoriaRepository;
import br.com.vanguarderp.repository.ChamadoRepository;
import br.com.vanguarderp.repository.ClienteFuncionarioRepository;
import br.com.vanguarderp.repository.EmpresaRepository;
import br.com.vanguarderp.repository.ItemPedidoRepository;
import br.com.vanguarderp.repository.MensagemRepository;
import br.com.vanguarderp.repository.MovimentacaoProdutoRepository;
import br.com.vanguarderp.repository.PedidoRepository;
import br.com.vanguarderp.repository.PessoaRepository;
import br.com.vanguarderp.repository.ProdutoRepository;
import br.com.vanguarderp.repository.RoleRepository;
import br.com.vanguarderp.repository.RoleUsuarioRepository;
import br.com.vanguarderp.repository.UsuarioRepository;
import br.com.vanguarderp.security.UsuarioAutenticado;
import br.com.vanguarderp.util.ObjectMapperUtil;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

/**
 * Base dos testes de controller: banco PostgreSQL real, sem mocks.
 * Cada teste roda dentro da transação do TestSpringContext e sofre rollback no final,
 * então os dados criados pelas fábricas abaixo nunca ficam no banco.
 *
 * Usuário 1 do V1__init.sql (empresa 1) é o ROLE_ADMIN; o ROLE_USER é criado no próprio teste.
 */
public abstract class BaseControllerTest extends TestSpringContext {

	protected static final Long EMPRESA_ID = 1L;
	protected static final Long ADMIN_ID = 1L;
	/* Hash Argon2 de "sport clube do recife" (mesma senha dos usuários do V1__init.sql) */
	protected static final String SENHA_PADRAO = "sport clube do recife";
	protected static final String HASH_SENHA_PADRAO = "$argon2id$v=19$m=19456,t=2,p=1$h55mNr9p4WLZdKJPl+FWRw$Co3DLQBZNFuNWvmAZZqIivAg48mIpOYyId+Msxg5nZs";
	protected static final long ID_INEXISTENTE = 999999999L;

	@Autowired
	protected MockMvc mockMvc;

	@Autowired
	protected ObjectMapperUtil objectMapper;

	@Autowired
	protected PlatformTransactionManager transactionManager;

	@Autowired
	protected UsuarioRepository usuarioRepository;

	@Autowired
	protected EmpresaRepository empresaRepository;

	@Autowired
	protected PessoaRepository pessoaRepository;

	@Autowired
	protected ClienteFuncionarioRepository clienteFuncionarioRepository;

	@Autowired
	protected CategoriaRepository categoriaRepository;

	@Autowired
	protected ProdutoRepository produtoRepository;

	@Autowired
	protected PedidoRepository pedidoRepository;

	@Autowired
	protected ItemPedidoRepository itemPedidoRepository;

	@Autowired
	protected MovimentacaoProdutoRepository movimentacaoProdutoRepository;

	@Autowired
	protected ChamadoRepository chamadoRepository;

	@Autowired
	protected MensagemRepository mensagemRepository;

	@Autowired
	protected RoleRepository roleRepository;

	@Autowired
	protected RoleUsuarioRepository roleUsuarioRepository;

	@PersistenceContext
	protected EntityManager entityManager;

	protected Usuario usuarioLogado;

	/* Usuário ROLE_USER criado sob demanda dentro da transação do teste */
	private Usuario usuarioComum;

	@BeforeEach
	public void autenticarAdminPorPadrao() {
		autenticarComo(ADMIN_ID);
	}

	@AfterEach
	public void limparAutenticacao() {
		SecurityContextHolder.clearContext();
	}

	protected Usuario usuarioComum() {
		if (usuarioComum == null) {
			usuarioComum = criarUsuario("ROLE_USER");
		}
		return usuarioComum;
	}

	protected void autenticarComoUsuarioComum() {
		autenticarComo(usuarioComum().getId());
	}

	/* Coloca no SecurityContext o mesmo principal que o JwtFilter montaria para esse usuário */
	protected void autenticarComo(Long idUsuario) {
		UsernamePasswordAuthenticationToken auth = new TransactionTemplate(transactionManager).execute(tx -> {
			Usuario usuario = usuarioRepository.buscarPorId(idUsuario, EMPRESA_ID).orElseThrow();
			usuario.getAuthorities().size();
			usuarioLogado = usuario;
			UsuarioAutenticado principal = new UsuarioAutenticado(usuario);
			return new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities());
		});

		SecurityContextHolder.getContext().setAuthentication(auth);
	}

	/* ---------- Requisições ---------- */

	protected ResultActions postJson(String url, Object body) throws Exception {
		String json = body instanceof String s ? s : objectMapper.objetoParaJson(body);
		return mockMvc.perform(post(url).contentType(MediaType.APPLICATION_JSON).content(json));
	}

	protected ResultActions getUrl(String url, String... params) throws Exception {
		var request = get(url);
		for (int i = 0; i < params.length; i += 2) {
			request.param(params[i], params[i + 1]);
		}
		return mockMvc.perform(request);
	}

	protected ResultActions deleteUrl(String url) throws Exception {
		return mockMvc.perform(delete(url));
	}

	protected Long idDaResposta(ResultActions result) throws Exception {
		Number id = JsonPath.read(result.andReturn().getResponse().getContentAsString(), "$.id");
		return id.longValue();
	}

	protected static Map<String, Object> mapa(Object... chavesValores) {
		Map<String, Object> mapa = new LinkedHashMap<>();
		for (int i = 0; i < chavesValores.length; i += 2) {
			mapa.put((String) chavesValores[i], chavesValores[i + 1]);
		}
		return mapa;
	}

	/* Sufixo curto e único para campos com unique constraint (cpf tem no máximo 20 caracteres) */
	protected static String sufixo() {
		return Long.toString(System.nanoTime(), 36);
	}

	/* CPF com dígitos verificadores válidos (o model Pessoa valida com @CPF) */
	protected static String cpfValido() {
		int[] d = new int[11];
		java.util.concurrent.ThreadLocalRandom random = java.util.concurrent.ThreadLocalRandom.current();
		do {
			for (int i = 0; i < 9; i++) {
				d[i] = random.nextInt(10);
			}
		} while (d[0] == d[1] && d[1] == d[2]);
		d[9] = digitoVerificador(d, 9, new int[] {10, 9, 8, 7, 6, 5, 4, 3, 2});
		d[10] = digitoVerificador(d, 10, new int[] {11, 10, 9, 8, 7, 6, 5, 4, 3, 2});
		return juntar(d);
	}

	/* CNPJ numérico com dígitos verificadores válidos (o model Pessoa valida com @CNPJ) */
	protected static String cnpjValido() {
		int[] d = new int[14];
		java.util.concurrent.ThreadLocalRandom random = java.util.concurrent.ThreadLocalRandom.current();
		for (int i = 0; i < 12; i++) {
			d[i] = random.nextInt(10);
		}
		d[12] = digitoVerificador(d, 12, new int[] {5, 4, 3, 2, 9, 8, 7, 6, 5, 4, 3, 2});
		d[13] = digitoVerificador(d, 13, new int[] {6, 5, 4, 3, 2, 9, 8, 7, 6, 5, 4, 3, 2});
		return juntar(d);
	}

	private static int digitoVerificador(int[] digitos, int quantidade, int[] pesos) {
		int soma = 0;
		for (int i = 0; i < quantidade; i++) {
			soma += digitos[i] * pesos[i];
		}
		int resto = soma % 11;
		return resto < 2 ? 0 : 11 - resto;
	}

	private static String juntar(int[] digitos) {
		StringBuilder sb = new StringBuilder();
		for (int digito : digitos) {
			sb.append(digito);
		}
		return sb.toString();
	}

	/* ---------- Fábricas de dados (gravam direto pelo repository, dentro da transação do teste) ---------- */

	protected Empresa empresa() {
		return empresaRepository.buscarPorId(EMPRESA_ID);
	}

	protected Usuario usuario(Long id) {
		return usuarioRepository.buscarPorId(id, EMPRESA_ID).orElseThrow();
	}

	protected Pessoa criarPessoa(String nome) {
		return criarPessoa(nome, empresa());
	}

	protected Pessoa criarPessoa(String nome, Empresa empresa) {
		String s = sufixo();
		Pessoa pessoa = new Pessoa();
		pessoa.setNome(nome);
		pessoa.setTelefone("(81) 90000-0000");
		pessoa.setCpf(cpfValido());
		pessoa.setEmail("teste." + s + "@vanguard.test");
		pessoa.setTipoPessoa(TipoPessoa.PF);
		pessoa.setCep("50000-000");
		pessoa.setLogradouro("Rua de Teste, 1");
		pessoa.setBairro("Centro");
		pessoa.setEstado("PE");
		pessoa.setCidade("Recife");
		pessoa.setPais("Brasil");
		pessoa.setEmpresa(empresa);
		return pessoaRepository.saveAndFlush(pessoa);
	}

	protected ClienteFuncionario criarClienteFuncionario(Pessoa pessoa, TipoClienteFuncionario tipo) {
		ClienteFuncionario cf = new ClienteFuncionario();
		cf.setPessoa(pessoa);
		cf.setTipoClienteFuncionario(tipo);
		cf.setEmpresa(pessoa.getEmpresa());
		return clienteFuncionarioRepository.saveAndFlush(cf);
	}

	protected Categoria criarCategoria(String nome) {
		Categoria categoria = new Categoria();
		categoria.setNome(nome);
		categoria.setEmpresa(empresa());
		return categoriaRepository.saveAndFlush(categoria);
	}

	protected Produto criarProduto(String nome, double preco, double estoque) {
		return criarProduto(nome, preco, estoque, criarCategoria("Cat " + nome));
	}

	protected Produto criarProduto(String nome, double preco, double estoque, Categoria categoria) {
		Produto produto = new Produto();
		produto.setNome(nome);
		produto.setImagem("sem-imagem.png");
		produto.setUnidadeMedida(UnidadeMedida.UNIDADE);
		produto.setPreco(preco);
		produto.setEstoque(estoque);
		produto.setEstoqueMin(1.0);
		produto.setCodigoBarra("CB" + sufixo());
		produto.setCategoria(categoria);
		produto.setEmpresa(categoria.getEmpresa());
		return produtoRepository.saveAndFlush(produto);
	}

	protected Pedido criarPedido(StatusPedido status) {
		Pedido pedido = new Pedido();
		pedido.setNumeroPedido("PED-" + sufixo());
		pedido.setStatus(status);
		pedido.setTipoPedido(TipoPedido.VENDA);
		pedido.setDataPedido(LocalDate.now());
		pedido.setFormaPagamento(FormaPagamento.PIX);
		pedido.setVendedor(usuario(ADMIN_ID));
		pedido.setCliente(usuarioComum());
		pedido.setEmpresa(empresa());
		return pedidoRepository.saveAndFlush(pedido);
	}

	protected ItemPedido criarItem(Pedido pedido, Produto produto, double quantidade) {
		BigDecimal subTotal = BigDecimal.valueOf(produto.getPreco() * quantidade).setScale(2);
		ItemPedido item = new ItemPedido();
		item.setPedido(pedido);
		item.setProduto(produto);
		item.setQuantidade(quantidade);
		item.setSubTotal(subTotal);
		item.setTotal(subTotal);
		item.setEmpresa(empresa());
		return itemPedidoRepository.saveAndFlush(item);
	}

	/* Pessoa + cliente/funcionário + usuário + perfil, como o cadastro real monta */
	protected Usuario criarUsuario(String acesso) {
		Pessoa pessoa = criarPessoa("Usuario Teste " + sufixo());
		ClienteFuncionario cf = criarClienteFuncionario(pessoa, TipoClienteFuncionario.FUNCIONARIO);

		Usuario usuario = new Usuario();
		usuario.setLogin("usuario." + sufixo() + "@vanguard.test");
		usuario.setSenha(HASH_SENHA_PADRAO);
		usuario.setLiberado(true);
		usuario.setClienteFuncionario(cf);
		usuario.setEmpresa(pessoa.getEmpresa());
		usuario = usuarioRepository.saveAndFlush(usuario);

		cf.setUsuario(usuario);
		clienteFuncionarioRepository.saveAndFlush(cf);

		RoleUsuario roleUsuario = new RoleUsuario();
		roleUsuario.setUsuario(usuario);
		roleUsuario.setAcesso(roleRepository.buscaPorAcesso(acesso).get(0));
		roleUsuarioRepository.saveAndFlush(roleUsuario);

		/* recarrega a lista de acessos (ManyToMany) que acabou de ganhar o perfil */
		entityManager.refresh(usuario);
		return usuario;
	}

	protected Chamado criarChamado(StatusChamado status) {
		Chamado chamado = new Chamado();
		chamado.setTitulo("Chamado teste " + sufixo());
		chamado.setDescricao("Descrição do chamado de teste");
		chamado.setTipoChamado(TipoChamado.SUPORTE);
		chamado.setStatus(status);
		chamado.setPrioridade(PrioridadeChamado.MEDIA);
		chamado.setDataAbertura(LocalDate.now());
		chamado.setAtendente(usuario(ADMIN_ID));
		chamado.setCliente(usuarioComum());
		chamado.setUsuarioAbertura(usuario(ADMIN_ID));
		chamado.setEmpresa(empresa());
		return chamadoRepository.saveAndFlush(chamado);
	}

	protected Mensagem criarMensagem(Chamado chamado, String conteudo) {
		Mensagem mensagem = new Mensagem();
		mensagem.setChamado(chamado);
		mensagem.setConteudo(conteudo);
		mensagem.setDataEnvio(LocalDateTime.now());
		mensagem.setLida(false);
		mensagem.setAtendente(chamado.getAtendente());
		mensagem.setCliente(chamado.getCliente());
		mensagem.setEmpresa(empresa());
		return mensagemRepository.saveAndFlush(mensagem);
	}
}
