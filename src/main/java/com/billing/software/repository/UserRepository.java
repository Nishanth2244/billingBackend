package com.billing.software.repository;

import java.util.List;
import java.util.Optional;

import com.billing.software.entity.Role;
import org.springframework.data.jpa.repository.JpaRepository;

import com.billing.software.entity.User;


public interface UserRepository extends JpaRepository<User, Long> {
	
	Optional<User> findByEmail(String email);
	
	boolean existsByEmail(String email);

    List<User> findAllByRolesContaining(Role role);
}