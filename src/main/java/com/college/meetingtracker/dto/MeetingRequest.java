package com.college.meetingtracker.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

public record MeetingRequest(
        @NotBlank(message = "Meeting title is required")
        @Size(max = 255, message = "Meeting title must be 255 characters or fewer")
        String meetingTitle,

        @NotBlank(message = "Meeting type is required")
        String meetingType,

        @NotBlank(message = "Department is required")
        String department,

        @NotNull(message = "Meeting date is required")
        LocalDate meetingDate,

        @NotNull(message = "Meeting time is required")
        LocalTime meetingTime,

        @NotBlank(message = "Venue is required")
        @Size(max = 200, message = "Venue must be 200 characters or fewer")
        String venue,

        List<String> agendas
) {
}
