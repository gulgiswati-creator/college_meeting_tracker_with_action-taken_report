package com.college.meetingtracker.service;

import com.college.meetingtracker.dto.ActionItemResponse;
import com.college.meetingtracker.dto.StatusUpdateRequest;
import com.college.meetingtracker.model.ActionItem;
import com.college.meetingtracker.model.AgendaItem;
import com.college.meetingtracker.model.Role;
import com.college.meetingtracker.model.User;
import com.college.meetingtracker.repository.ActionItemRepository;
import com.college.meetingtracker.repository.AgendaItemRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class ActionItemService {

    private final ActionItemRepository actionItemRepository;
    private final AgendaItemRepository agendaItemRepository;
    private final AuthService authService;

    public ActionItemService(ActionItemRepository actionItemRepository,
                             AgendaItemRepository agendaItemRepository,
                             AuthService authService) {
        this.actionItemRepository = actionItemRepository;
        this.agendaItemRepository = agendaItemRepository;
        this.authService = authService;
    }

    /**
     * Automatically creates an ActionItem from a saved AgendaItem using the exact required mapping:
     * actionItem.taskDescription = agendaItem.discussion
     * actionItem.assignedTo      = agendaItem.inChargeId
     * actionItem.actionPlanned   = agendaItem.actionPlanned
     * actionItem.meetingId       = agendaItem.meetingId
     * actionItem.agendaId        = agendaItem.agendaId
     */
    @Transactional
    public ActionItemResponse assignTaskFromAgenda(Long agendaId) {
        User currentUser = authService.getCurrentUser();
        if (currentUser.getRole() != Role.HOD) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only HOD can assign tasks.");
        }

        AgendaItem agendaItem = agendaItemRepository.findById(agendaId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Agenda item not found."));

        if (agendaItem.getInCharge() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "In-Charge is missing for this agenda. Please edit the agenda and select an In-Charge before assigning.");
        }

        if (actionItemRepository.existsByAgendaItem_AgendaId(agendaId)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "A task is already assigned for this agenda item.");
        }

        ActionItem actionItem = new ActionItem();
        actionItem.setTaskDescription(agendaItem.getDiscussion() == null ? "" : agendaItem.getDiscussion());
        actionItem.setAssignedTo(agendaItem.getInCharge());
        actionItem.setActionPlanned(agendaItem.getActionPlanned() == null ? "" : agendaItem.getActionPlanned());
        actionItem.setMeeting(agendaItem.getMeeting());
        actionItem.setAgendaItem(agendaItem);
        actionItem.setStatus("");
        actionItem.setFinalStatus("");

        return toResponse(actionItemRepository.save(actionItem));
    }

    @Transactional(readOnly = true)
    public List<ActionItemResponse> getTasks(Long meetingId, Long facultyId, String status) {
        User currentUser = authService.getCurrentUser();

        List<ActionItem> source;
        if (currentUser.getRole() == Role.FACULTY) {
            source = actionItemRepository.findByAssignedTo_UserIdOrderByUpdatedAtDescActionIdDesc(currentUser.getUserId());
        } else if (meetingId != null) {
            source = actionItemRepository.findByMeeting_MeetingIdOrderByAgendaItem_AgendaIdAsc(meetingId);
        } else if (facultyId != null) {
            source = actionItemRepository.findByAssignedTo_UserIdOrderByUpdatedAtDescActionIdDesc(facultyId);
        } else {
            source = actionItemRepository.findAllByOrderByUpdatedAtDescActionIdDesc();
        }

        return source.stream()
                .filter(a -> meetingId == null || a.getMeeting().getMeetingId().equals(meetingId))
                .filter(a -> facultyId == null || currentUser.getRole() == Role.FACULTY
                        || a.getAssignedTo().getUserId().equals(facultyId))
                .filter(a -> status == null || status.isBlank()
                        || a.getFinalStatus().toLowerCase().contains(status.trim().toLowerCase()))
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<ActionItemResponse> getTasksByMeeting(Long meetingId) {
        return getTasks(meetingId, null, null);
    }

    @Transactional(readOnly = true)
    public List<ActionItemResponse> getTasksByFaculty(Long facultyId) {
        User currentUser = authService.getCurrentUser();
        if (currentUser.getRole() == Role.FACULTY && !currentUser.getUserId().equals(facultyId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "Faculty members can only view their own assigned tasks.");
        }
        return getTasks(null, facultyId, null);
    }

    @Transactional
    public ActionItemResponse updateFinalStatus(Long actionId, StatusUpdateRequest request) {
        User currentUser = authService.getCurrentUser();
        if (currentUser.getRole() == Role.PRINCIPAL || currentUser.getRole() == Role.SECRETARY) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "Principal and Secretary have view-only access and cannot update task status.");
        }

        ActionItem actionItem = actionItemRepository.findById(actionId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Action item not found."));

        if (currentUser.getRole() == Role.FACULTY
                && !actionItem.getAssignedTo().getUserId().equals(currentUser.getUserId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "You cannot modify another faculty member's task.");
        }

        String finalStatusText = request.finalStatus() == null ? "" : request.finalStatus().trim();
        actionItem.setFinalStatus(finalStatusText);
        actionItem.setStatus(finalStatusText.isEmpty() ? "" : "UPDATED");

        return toResponse(actionItemRepository.save(actionItem));
    }

    public ActionItemResponse toResponse(ActionItem action) {
        return new ActionItemResponse(
                action.getActionId(),
                action.getAgendaItem().getAgendaId(),
                action.getMeeting().getMeetingId(),
                action.getMeeting().getMeetingTitle(),
                action.getMeeting().getMeetingDate(),
                action.getMeeting().getDepartment(),
                action.getAgendaItem().getAgendaTitle(),
                action.getTaskDescription(),
                action.getActionPlanned(),
                action.getAssignedTo().getUserId(),
                action.getAssignedTo().getName(),
                action.getStatus(),
                action.getFinalStatus(),
                action.getCreatedAt(),
                action.getUpdatedAt()
        );
    }
}
