package com.college.meetingtracker.dto;

public record AtrRowDto(
        int serialNo,
        Long agendaId,
        String agendaTitle,
        String discussion,
        String actionPlanned,
        String inChargeName,
        String status,
        String finalStatus
) {
}
