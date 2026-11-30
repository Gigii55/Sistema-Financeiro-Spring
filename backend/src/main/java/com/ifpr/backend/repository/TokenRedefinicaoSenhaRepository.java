package com.ifpr.backend.repository;

import java.time.LocalDateTime;
import java.util.Optional;

import com.ifpr.backend.entity.TokenRedefinicaoSenha;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface TokenRedefinicaoSenhaRepository extends JpaRepository<TokenRedefinicaoSenha, Long> {

    @Query("select t.usuario.id from TokenRedefinicaoSenha t where t.token = :resumo")
    Optional<Long> buscarUsuarioId(String resumo);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<TokenRedefinicaoSenha> findByToken(String resumo);

    boolean existsByUsuarioIdAndExpiraEmAfter(Long usuarioId, LocalDateTime limite);

    @Modifying
    @Query("update TokenRedefinicaoSenha t set t.utilizado = true where t.usuario.id = :usuarioId and t.utilizado = false")
    void invalidarPendentes(Long usuarioId);
}
