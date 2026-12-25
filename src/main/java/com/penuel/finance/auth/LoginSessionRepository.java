package com.penuel.finance.auth;

import java.time.Instant;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface LoginSessionRepository extends JpaRepository<LoginSession, UUID> {

    @Modifying
    @Query("delete from LoginSession s where s.id = :id")
    void deleteSession(@Param("id") UUID id);

    @Modifying
    @Query("delete from LoginSession s where s.userId = :userId")
    void deleteAllForUser(@Param("userId") Long userId);

    @Modifying
    @Query("delete from LoginSession s where s.expiresAt < :time")
    void deleteExpiredBefore(@Param("time") Instant time);
}
