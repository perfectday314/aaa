package com.campus.bike.dao;

import com.campus.bike.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByStudentId(String studentId);
    Optional<User> findByUsername(String username);
    boolean existsByStudentId(String studentId);
    boolean existsByUsername(String username);
}