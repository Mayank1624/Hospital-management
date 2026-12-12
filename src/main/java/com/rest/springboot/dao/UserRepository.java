
package com.rest.springboot.dao;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import com.rest.springboot.entity.User;

public interface UserRepository extends JpaRepository<User, Integer> {

    Optional<User> findByEmail(String email);

    boolean existsByEmail(String email);
}

