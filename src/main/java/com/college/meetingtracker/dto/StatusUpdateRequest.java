package com.college.meetingtracker.dto;

public record StatusUpdateRequest(
        String status,
        String finalStatus
) {
}
