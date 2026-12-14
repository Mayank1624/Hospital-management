
package com.rest.springboot.dao;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.rest.springboot.entity.User;

public interface UserRepository extends JpaRepository<User, Integer> {

    Optional<User> findByEmail(String email);

    boolean existsByEmail(String email);

    List<User> findByRoleIgnoreCase(String role);

    // Search patient by name
    List<User> findByRoleIgnoreCaseAndNameContainingIgnoreCase(
            String role, String name);

    // Search patient by phone
    List<User> findByRoleIgnoreCaseAndPhoneContaining(
            String role, String phone);

}
