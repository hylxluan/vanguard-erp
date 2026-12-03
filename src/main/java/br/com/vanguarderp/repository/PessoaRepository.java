package br.com.vanguarderp.repository;

import java.util.List;

import br.com.vanguarderp.annotations.IgnoreEmpresaId;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import br.com.vanguarderp.model.Pessoa;
import jakarta.transaction.Transactional;


@Repository
public interface PessoaRepository extends JpaVanguardRepository<Pessoa, Long> {

    @Query("select p from Pessoa p where p.empresa.id = :idEmpresa")
    List<Pessoa> findAll(@Param("idEmpresa") Long idEmpresa);

    @Query("select p from Pessoa p where p.empresa.id = :idEmpresa "
                                + " and unaccent(upper(trim(p.nome))) "
                                + " like unaccent(upper(concat('%', trim(:nome) ,'%')))" )
    List<Pessoa> buscaPorNome(@Param("nome") String nome, @Param("idEmpresa") Long idEmpresa);
    
    @Query("select count(p.id) > 0 from Pessoa p where p.empresa.id = :idEmpresa "
            + " and unaccent(upper(trim(p.nome))) "
            + " = unaccent(upper(trim(:nome)))")
    boolean existePorNome(@Param("nome") String nome, @Param("idEmpresa") Long idEmpresa);

    @Query("select count(p.id) > 0 from Pessoa p where p.empresa.id = :idEmpresa "
            + " and unaccent(upper(trim(p.nome))) "
            + " = unaccent(upper(trim(:nome))) and p.id <> :id")
    boolean existePorNomeDiferenteId(@Param("id") Long id, @Param("nome") String nome, @Param("idEmpresa") Long idEmpresa);    
    
    @Transactional
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("delete from Pessoa p where p.empresa.id = :idEmpresa and p.id = :id")
    void deleteById(@Param("id") Long id, @Param("idEmpresa") Long idEmpresa);


	/* CPF, CNPJ, e-mail e inscrição estadual têm unique constraint no banco inteiro, então a checagem também é global */
	@IgnoreEmpresaId(motivo = "unique constraint global de cpf na tabela pessoa")
	@Query("select count(p.id) > 0 from Pessoa p where trim(p.cpf) = trim(:cpf) and (:id is null or p.id <> :id)")
	boolean existePorCpf(@Param("cpf") String cpf, @Param("id") Long idIgnorado);

	@IgnoreEmpresaId(motivo = "unique constraint global de cnpj na tabela pessoa")
	@Query("select count(p.id) > 0 from Pessoa p where trim(p.cnpj) = trim(:cnpj) and (:id is null or p.id <> :id)")
	boolean existePorCnpj(@Param("cnpj") String cnpj, @Param("id") Long idIgnorado);

	@IgnoreEmpresaId(motivo = "unique constraint global de email na tabela pessoa")
	@Query("select count(p.id) > 0 from Pessoa p where upper(trim(p.email)) = upper(trim(:email)) and (:id is null or p.id <> :id)")
	boolean existePorEmail(@Param("email") String email, @Param("id") Long idIgnorado);

	@IgnoreEmpresaId(motivo = "unique constraint global de inscricao_estadual na tabela pessoa")
	@Query("select count(p.id) > 0 from Pessoa p where trim(p.inscricaoEstadual) = trim(:ie) and (:id is null or p.id <> :id)")
	boolean existePorInscricaoEstadual(@Param("ie") String inscricaoEstadual, @Param("id") Long idIgnorado);

}
