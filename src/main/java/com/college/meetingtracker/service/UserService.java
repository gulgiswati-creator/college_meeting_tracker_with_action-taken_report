package com.college.meetingtracker.service;

import com.college.meetingtracker.dto.UserDto;
import com.college.meetingtracker.model.Role;
import com.college.meetingtracker.repository.UserRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class UserService {

    private final UserRepository userRepository;

    public UserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    /**
     * Returns all users eligible to be selected as In-Charge (FACULTY and HOD).
     * Allows HOD to assign tasks to faculty members or to themselves.
     */
    public List<UserDto> getAssignableUsers() {
        return userRepository.findByRoleInOrderByNameAsc(List.of(Role.HOD, Role.FACULTY))
                .stream()
                .map(UserDto::from)
                .toList();
    }

    public List<UserDto> getAllUsers() {
        return userRepository.findAllByOrderByNameAsc()
                .stream()
                .map(UserDto::from)
                .toList();
    }
}
