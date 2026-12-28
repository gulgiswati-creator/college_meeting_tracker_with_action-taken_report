package com.college.meetingtracker.dto;

public record AgendaResponse(
        Long agendaId,
        Long meetingId,
        String meetingTitle,
        String agendaTitle,
        String discussion,
        String actionPlanned,
        Long inChargeId,
        String inChargeName,
        String inChargeRole,
        boolean taskAssigned,
        Long actionId,
        String status,
        String finalStatus
) {
}
