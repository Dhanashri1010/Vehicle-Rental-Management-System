package com.rental.identity_service.repository;

import com.rental.identity_service.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<User , Long> {
    Optional<User> findByEmail(String email);

    Optional<User> findByMobile(String mobile);

    boolean existsByEmail(String email);

    boolean existsByMobile(String mobile);

    boolean existsByRoles_Name(String roleName);

    List<User> findByRoles_NameOrderByIdDesc(String roleName);

    List<User> findAllByOrderByIdDesc();
}
