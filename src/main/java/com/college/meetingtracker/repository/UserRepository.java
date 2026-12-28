package com.college.meetingtracker.repository;

import com.college.meetingtracker.model.Role;
import com.college.meetingtracker.model.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByEmailIgnoreCase(String email);
    List<User> findByRoleInOrderByNameAsc(List<Role> roles);
    List<User> findAllByOrderByNameAsc();
}
