package com.college.meetingtracker.service;

import com.college.meetingtracker.dto.DashboardSummaryDto;
import com.college.meetingtracker.dto.MeetingResponse;
import com.college.meetingtracker.model.Role;
import com.college.meetingtracker.model.User;
import com.college.meetingtracker.repository.ActionItemRepository;
import com.college.meetingtracker.repository.AgendaItemRepository;
import com.college.meetingtracker.repository.MeetingRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class DashboardService {

    private final MeetingRepository meetingRepository;
    private final AgendaItemRepository agendaItemRepository;
    private final ActionItemRepository actionItemRepository;
    private final MeetingService meetingService;
    private final AuthService authService;

    public DashboardService(MeetingRepository meetingRepository,
                            AgendaItemRepository agendaItemRepository,
                            ActionItemRepository actionItemRepository,
                            MeetingService meetingService,
                            AuthService authService) {
        this.meetingRepository = meetingRepository;
        this.agendaItemRepository = agendaItemRepository;
        this.actionItemRepository = actionItemRepository;
        this.meetingService = meetingService;
        this.authService = authService;
    }

    @Transactional(readOnly = true)
    public DashboardSummaryDto getSummary() {
        User currentUser = authService.getCurrentUser();
        long totalMeetings = meetingRepository.count();
        long totalAgendaItems = agendaItemRepository.count();

        long totalAssignedTasks;
        long updatedTasks;

        if (currentUser.getRole() == Role.FACULTY) {
            Long uid = currentUser.getUserId();
            totalAssignedTasks = actionItemRepository.countByAssignedTo_UserId(uid);
            updatedTasks = actionItemRepository.countByAssignedToWithFinalStatus(uid);
        } else {
            totalAssignedTasks = actionItemRepository.count();
            updatedTasks = actionItemRepository.countWithFinalStatus();
        }

        long awaitingTasks = Math.max(0, totalAssignedTasks - updatedTasks);

        List<MeetingResponse> recentMeetings = meetingRepository
                .findTop5ByOrderByMeetingDateDescMeetingTimeDescMeetingIdDesc()
                .stream()
                .map(meetingService::toResponse)
                .toList();

        return new DashboardSummaryDto(
                totalMeetings,
                totalAgendaItems,
                totalAssignedTasks,
                awaitingTasks,
                0,
                updatedTasks,
                recentMeetings
        );
    }
}
