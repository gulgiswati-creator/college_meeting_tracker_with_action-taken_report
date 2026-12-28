package com.college.meetingtracker.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;

public record ActionItemResponse(
        Long actionId,
        Long agendaId,
        Long meetingId,
        String meetingTitle,
        LocalDate meetingDate,
        String department,
        String agendaTitle,
        String taskDescription,
        String actionPlanned,
        Long assignedToId,
        String assignedToName,
        String status,
        String finalStatus,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
}
