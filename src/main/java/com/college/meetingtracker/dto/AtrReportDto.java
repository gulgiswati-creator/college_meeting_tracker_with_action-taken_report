package com.college.meetingtracker.dto;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

public record AtrReportDto(
        String societyHeading,
        String trustLine,
        String collegeName,
        String departmentHeading,
        String reportHeading,
        Long meetingId,
        String meetingTitle,
        String meetingType,
        String department,
        LocalDate meetingDate,
        LocalTime meetingTime,
        String venue,
        List<AtrRowDto> rows
) {
}
