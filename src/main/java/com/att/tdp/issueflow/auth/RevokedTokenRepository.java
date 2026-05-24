package com.att.tdp.issueflow.auth;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;

public interface RevokedTokenRepository extends JpaRepository<RevokedToken, Long> {

    boolean existsByJti(String jti);

    void deleteAllByExpiresAtBefore(Instant cutoff);
}
