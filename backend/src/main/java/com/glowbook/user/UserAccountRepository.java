package com.glowbook.user;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface UserAccountRepository extends MongoRepository<UserAccount, String> {
	Optional<UserAccount> findByEmail(String email);

	boolean existsByEmail(String email);

	List<UserAccount> findByRolesContaining(UserRole role);

	Page<UserAccount> findByEmailContainingIgnoreCaseOrNameContainingIgnoreCase(
			String email, String name, Pageable pageable);
}
