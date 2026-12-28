package com.penuel.finance.users;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByUsername(String username);
    boolean existsByUsername(String username);
    boolean existsByEmail(String email);

    /** Demo users without a working login. Skips the ones that another request is deleting right now. */
    @Query(value = """
        select u.id from users u
        where u.demo and not exists (select 1 from login_sessions s where s.user_id = u.id and s.expires_at > :now)
        for update skip locked
        """, nativeQuery = true)
    List<Long> findEndedDemos(@Param("now") Instant now);

}