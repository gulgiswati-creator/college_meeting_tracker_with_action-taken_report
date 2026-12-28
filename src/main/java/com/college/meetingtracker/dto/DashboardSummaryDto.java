package com.college.meetingtracker.dto;

import java.util.List;

public record DashboardSummaryDto(
        long totalMeetings,
        long totalAgendaItems,
        long totalAssignedTasks,
        long pendingTasks,
        long inProgressTasks,
        long completedTasks,
        List<MeetingResponse> recentMeetings
) {
}
