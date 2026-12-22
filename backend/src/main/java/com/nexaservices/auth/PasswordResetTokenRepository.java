package com.nexaservices.auth;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface PasswordResetTokenRepository extends JpaRepository<PasswordResetToken, UUID> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select token from PasswordResetToken token where token.id = :id")
    Optional<PasswordResetToken> findByIdForUpdate(@Param("id") UUID id);

    @Modifying
    @Query("update PasswordResetToken token set token.used = true where token.user.id = :userId and token.used = false")
    int invalidateUnusedForUser(@Param("userId") UUID userId);

    @Modifying
    @Query("update PasswordResetToken token set token.used = true "
            + "where token.user.id = :userId and token.used = false and token.id <> :currentTokenId")
    int invalidateUnusedForUserExcept(@Param("userId") UUID userId,
                                      @Param("currentTokenId") UUID currentTokenId);
}
