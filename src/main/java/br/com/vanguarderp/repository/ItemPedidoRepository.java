package br.com.vanguarderp.repository;

import java.util.List;

import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import br.com.vanguarderp.model.ItemPedido;
import jakarta.transaction.Transactional;

@Repository
public interface ItemPedidoRepository extends JpaVanguardRepository<ItemPedido, Long> {

    @Query("select c from ItemPedido c where c.empresa.id = :idEmpresa and c.pedido.id = :idPedido")
    List<ItemPedido> findAll(@Param("idPedido") Long idPedido, @Param("idEmpresa") Long idEmpresa); 

    @Query("select c from ItemPedido c where c.empresa.id = :idEmpresa and c.pedido.id = :idPedido "
                                + " and unaccent(upper(trim(c.produto.nome))) "
                                + " like unaccent(upper(concat('%', trim(:nome) ,'%')))" )
    List<ItemPedido> buscaPorNome(@Param("nome") String nome, @Param("idPedido") Long idPedido, @Param("idEmpresa") Long idEmpresa);
    
    
    
    @Query("select count(c.id) > 0 from ItemPedido c where c.empresa.id = :idEmpresa and c.pedido.id = :idPedido "
            + " and unaccent(upper(trim(c.produto.nome))) "
            + " = unaccent(upper(trim(:nome)))")
    boolean existePorNome(@Param("nome") String nome, @Param("idPedido") Long idPedido, @Param("idEmpresa") Long idEmpresa);
    
    @Query("select count(c.id) > 0 from ItemPedido c where c.empresa.id = :idEmpresa and c.pedido.id = :idPedido "
            + " and unaccent(upper(trim(c.produto.nome))) "
            + " = unaccent(upper(trim(:nome))) and c.id <> :id")
    boolean existePorNomeDiferenteId(@Param("id") Long id, @Param("nome") String nome, @Param("idPedido") Long idPedido, @Param("idEmpresa") Long idEmpresa);    
    
    @Transactional
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("delete from ItemPedido c where c.empresa.id = :idEmpresa and c.pedido.id = :idPedido and c.id = :id")
    void deleteById(@Param("id") Long id, @Param("idPedido") Long idPedido, @Param("idEmpresa") Long idEmpresa);

    @Query("select c from ItemPedido c where c.empresa.id = :idEmpresa and c.pedido.id = :idPedido")
    List<ItemPedido> findAllByPedido(@Param("idPedido") Long idPedido, @Param("idEmpresa") Long idEmpresa);

    /*Busca os itens de um pedido por partes ou nome do produto completo passado por parametro e da empresa passada por parametro*/
    @Query("select c from ItemPedido c where c.empresa.id = :idEmpresa and c.pedido.id = :idPedido "
                                + " and unaccent(upper(trim(c.produto.nome))) "
                                + " like unaccent(upper(concat('%', trim(:nome) ,'%')))" )
    List<ItemPedido> buscaPorNomePorPedido(@Param("nome") String nome, @Param("idPedido") Long idPedido, @Param("idEmpresa") Long idEmpresa);

    /*Retorna true se já existir item com o mesmo produto (nome) para a mesma empresa e pedido*/
    @Query("select count(c.id) > 0 from ItemPedido c where c.empresa.id = :idEmpresa and c.pedido.id = :idPedido "
            + " and unaccent(upper(trim(c.produto.nome))) "
            + " = unaccent(upper(trim(:nome)))")
    boolean existePorNomePorPedido(@Param("nome") String nome, @Param("idPedido") Long idPedido, @Param("idEmpresa") Long idEmpresa);

    /*Verifica se existe outro item no mesmo pedido com o mesmo produto (nome) mas ID diferentes da que está tentando atualizar*/
    @Query("select count(c.id) > 0 from ItemPedido c where c.empresa.id = :idEmpresa and c.pedido.id = :idPedido "
            + " and unaccent(upper(trim(c.produto.nome))) "
            + " = unaccent(upper(trim(:nome))) and c.id <> :id")
    boolean existePorNomeDiferenteIdPorPedido(@Param("id") Long id, @Param("nome") String nome, @Param("idPedido") Long idPedido, @Param("idEmpresa") Long idEmpresa);

    /*Delete de um item de pedido de uma determinada empresa e pedido*/
    @Transactional
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("delete from ItemPedido c where c.empresa.id = :idEmpresa and c.pedido.id = :idPedido and c.id = :id")
    void deleteByIdAndPedido(@Param("id") Long id, @Param("idPedido") Long idPedido, @Param("idEmpresa") Long idEmpresa);


    /* Mesmo produto não pode aparecer duas vezes no mesmo pedido: altera-se a quantidade do item existente */
    @Query("select count(c.id) > 0 from ItemPedido c where c.empresa.id = :idEmpresa and c.pedido.id = :idPedido "
            + " and c.produto.id = :idProduto and (:id is null or c.id <> :id)")
    boolean existePorProdutoNoPedido(@Param("idProduto") Long idProduto, @Param("idPedido") Long idPedido,
                                     @Param("id") Long idIgnorado, @Param("idEmpresa") Long idEmpresa);

    @Query("select count(c.id) > 0 from ItemPedido c where c.empresa.id = :idEmpresa and c.produto.id = :idProduto")
    boolean existePorProduto(@Param("idProduto") Long idProduto, @Param("idEmpresa") Long idEmpresa);

    @Query("select coalesce(sum(c.total), 0) from ItemPedido c where c.empresa.id = :idEmpresa and c.pedido.id = :idPedido")
    java.math.BigDecimal somaTotalPorPedido(@Param("idPedido") Long idPedido, @Param("idEmpresa") Long idEmpresa);

    @Transactional
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("delete from ItemPedido c where c.empresa.id = :idEmpresa and c.pedido.id = :idPedido")
    void deleteAllByPedido(@Param("idPedido") Long idPedido, @Param("idEmpresa") Long idEmpresa);

}
