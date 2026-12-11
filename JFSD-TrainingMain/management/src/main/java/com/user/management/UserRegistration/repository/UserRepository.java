package com.user.management.UserRegistration.repository;

import com.user.management.UserRegistration.model.User;
import org.springframework.data.mongodb.repository.MongoRepository;
import java.util.Optional;

public interface UserRepository extends MongoRepository<User, Long> {
    Optional<User> findByEmailIgnoreCase(String email);
}
