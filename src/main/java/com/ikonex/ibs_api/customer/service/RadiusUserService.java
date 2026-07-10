package com.ikonex.ibs_api.customer.service;

import com.ikonex.ibs_api.common.util.RadiusPasswordUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDateTime;

@Slf4j
@Service
@RequiredArgsConstructor
public class RadiusUserService {

    private final JdbcTemplate jdbcTemplate;
    private final RadiusPasswordUtil radiusPasswordUtil;

    @Transactional
    public void createUser(String username, String password, String rateLimit, LocalDateTime expiryDate) {

        jdbcTemplate.update("DELETE FROM radcheck WHERE username = ?", username);
        jdbcTemplate.update("DELETE FROM radreply WHERE username = ?", username);

        String ntHash = radiusPasswordUtil.generateNtHash(password);

        jdbcTemplate.update(
                "INSERT INTO radcheck (username, attribute, op, value) VALUES (?, 'NT-Password', ':=', ?)",
                username, ntHash
        );

        if (rateLimit != null && !rateLimit.isBlank()) {
            jdbcTemplate.update(
                    "INSERT INTO radreply (username, attribute, op, value) VALUES (?, 'Mikrotik-Rate-Limit', ':=', ?)",
                    username, rateLimit
            );
        }

        if (expiryDate != null) {
            long seconds = Duration.between(LocalDateTime.now(), expiryDate).getSeconds();

            if (seconds > 0) {
                jdbcTemplate.update(
                        "INSERT INTO radreply (username, attribute, op, value) VALUES (?, 'Session-Timeout', ':=', ?)",
                        username, String.valueOf(seconds)
                );
            }
        }

        log.info("Securely provisioned RADIUS user with NT-Hash: {}", username);
    }
}
