package com.server.mentorgrowth.repositories;

import com.server.mentorgrowth.enums.Role;
import com.server.mentorgrowth.entities.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, String> {
    boolean existsByEmail(String email);
    Optional<User> findByEmail(String email);
    List<User> findByRole(Role role);

    @Query("""
    SELECT u FROM User u
    WHERE u.id IN (:userIds)
    """)
    List<User> findUsersByIds(@Param("userIds") Collection<String> userIds);
}
