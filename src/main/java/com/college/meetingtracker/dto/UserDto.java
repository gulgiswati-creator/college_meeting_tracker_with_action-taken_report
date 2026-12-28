package com.college.meetingtracker.dto;

import com.college.meetingtracker.model.User;

public record UserDto(
        Long userId,
        String name,
        String email,
        String role,
        String department
) {
    public static UserDto from(User user) {
        return new UserDto(
                user.getUserId(),
                user.getName(),
                user.getEmail(),
                user.getRole().name(),
                user.getDepartment()
        );
    }
}
