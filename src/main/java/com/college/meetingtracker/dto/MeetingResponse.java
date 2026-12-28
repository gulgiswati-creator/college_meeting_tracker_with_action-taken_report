package com.college.meetingtracker.dto;

import java.time.LocalDate;
import java.time.LocalTime;

public record MeetingResponse(
        Long meetingId,
        String meetingTitle,
        String meetingType,
        String department,
        LocalDate meetingDate,
        LocalTime meetingTime,
        String venue,
        String defaultAgenda,
        Long createdById,
        String createdByName,
        long agendaCount,
        long assignedTaskCount
) {
}
