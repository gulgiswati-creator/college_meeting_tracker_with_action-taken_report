package com.college.meetingtracker.dto;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

public record MomReportDto(
        String societyHeading,
        String trustLine,
        String collegeName,
        String departmentHeading,
        Long meetingId,
        String meetingTitle,
        String meetingType,
        String department,
        LocalDate meetingDate,
        LocalTime meetingTime,
        String venue,
        String createdByName,
        List<MomItemDto> items,
        List<String> decisionsTaken,
        String meetingSummary
) {
    public record MomItemDto(
            int serialNo,
            Long agendaId,
            String agendaTitle,
            String discussion,
            String actionPlanned,
            String inChargeName,
            boolean taskAssigned,
            String status,
            String finalStatus
    ) {
    }
}
