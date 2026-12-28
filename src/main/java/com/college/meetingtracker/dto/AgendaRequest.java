package com.college.meetingtracker.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record AgendaRequest(
        @NotNull(message = "Meeting ID is required")
        Long meetingId,

        @NotBlank(message = "Agenda title is required")
        @Size(max = 255, message = "Agenda title must be 255 characters or fewer")
        String agendaTitle,

        String discussion,

        String actionPlanned,

        Long inChargeId
) {
}
