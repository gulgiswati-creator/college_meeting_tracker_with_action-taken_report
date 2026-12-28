package com.college.meetingtracker.service;

import com.college.meetingtracker.dto.AgendaRequest;
import com.college.meetingtracker.dto.AgendaResponse;
import com.college.meetingtracker.model.ActionItem;
import com.college.meetingtracker.model.AgendaItem;
import com.college.meetingtracker.model.Meeting;
import com.college.meetingtracker.model.Role;
import com.college.meetingtracker.model.User;
import com.college.meetingtracker.repository.ActionItemRepository;
import com.college.meetingtracker.repository.AgendaItemRepository;
import com.college.meetingtracker.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;

@Service
public class AgendaService {

    private final AgendaItemRepository agendaItemRepository;
    private final ActionItemRepository actionItemRepository;
    private final UserRepository userRepository;
    private final MeetingService meetingService;
    private final AuthService authService;

    public AgendaService(AgendaItemRepository agendaItemRepository,
                         ActionItemRepository actionItemRepository,
                         UserRepository userRepository,
                         MeetingService meetingService,
                         AuthService authService) {
        this.agendaItemRepository = agendaItemRepository;
        this.actionItemRepository = actionItemRepository;
        this.userRepository = userRepository;
        this.meetingService = meetingService;
        this.authService = authService;
    }

    @Transactional(readOnly = true)
    public List<AgendaResponse> getAgendasByMeeting(Long meetingId) {
        meetingService.findMeeting(meetingId);
        return agendaItemRepository.findByMeeting_MeetingIdOrderByAgendaIdAsc(meetingId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public AgendaResponse getAgendaById(Long agendaId) {
        return toResponse(findAgenda(agendaId));
    }

    @Transactional
    public AgendaResponse createAgenda(AgendaRequest request) {
        User currentUser = authService.getCurrentUser();
        requireHod(currentUser);

        Meeting meeting = meetingService.findMeeting(request.meetingId());
        User inCharge = request.inChargeId() == null ? null : findAssignableInCharge(request.inChargeId());

        AgendaItem agenda = new AgendaItem();
        agenda.setMeeting(meeting);
        agenda.setAgendaTitle(request.agendaTitle().trim());
        agenda.setDiscussion(safeTrim(request.discussion()));
        agenda.setActionPlanned(safeTrim(request.actionPlanned()));
        agenda.setInCharge(inCharge);

        return toResponse(agendaItemRepository.save(agenda));
    }

    @Transactional
    public AgendaResponse updateAgenda(Long agendaId, AgendaRequest request) {
        User currentUser = authService.getCurrentUser();
        requireHod(currentUser);

        AgendaItem agenda = findAgenda(agendaId);
        User inCharge = request.inChargeId() == null ? null : findAssignableInCharge(request.inChargeId());

        Optional<ActionItem> existingActionOpt = actionItemRepository.findByAgendaItem_AgendaId(agendaId);
        if (existingActionOpt.isPresent() && inCharge == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "In-Charge cannot be empty for an agenda that already has an assigned task.");
        }

        agenda.setAgendaTitle(request.agendaTitle().trim());
        agenda.setDiscussion(safeTrim(request.discussion()));
        agenda.setActionPlanned(safeTrim(request.actionPlanned()));
        agenda.setInCharge(inCharge);
        AgendaItem savedAgenda = agendaItemRepository.save(agenda);

        // Synchronize existing assigned action item WITHOUT overwriting faculty final status
        if (existingActionOpt.isPresent()) {
            ActionItem existingAction = existingActionOpt.get();
            existingAction.setTaskDescription(savedAgenda.getDiscussion());
            existingAction.setActionPlanned(savedAgenda.getActionPlanned());
            existingAction.setAssignedTo(savedAgenda.getInCharge());
            actionItemRepository.save(existingAction);
        }

        return toResponse(savedAgenda);
    }

    @Transactional
    public void deleteAgenda(Long agendaId) {
        User currentUser = authService.getCurrentUser();
        requireHod(currentUser);
        AgendaItem agenda = findAgenda(agendaId);
        agendaItemRepository.delete(agenda);
    }

    public AgendaItem findAgenda(Long agendaId) {
        return agendaItemRepository.findById(agendaId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Agenda item not found"));
    }

    public AgendaResponse toResponse(AgendaItem agenda) {
        Optional<ActionItem> actionOpt = actionItemRepository.findByAgendaItem_AgendaId(agenda.getAgendaId());
        User inCharge = agenda.getInCharge();
        return new AgendaResponse(
                agenda.getAgendaId(),
                agenda.getMeeting().getMeetingId(),
                agenda.getMeeting().getMeetingTitle(),
                agenda.getAgendaTitle(),
                agenda.getDiscussion() == null ? "" : agenda.getDiscussion(),
                agenda.getActionPlanned() == null ? "" : agenda.getActionPlanned(),
                inCharge == null ? null : inCharge.getUserId(),
                inCharge == null ? "" : inCharge.getName(),
                inCharge == null ? "" : inCharge.getRole().name(),
                actionOpt.isPresent(),
                actionOpt.map(ActionItem::getActionId).orElse(null),
                actionOpt.map(ActionItem::getStatus).orElse(""),
                actionOpt.map(ActionItem::getFinalStatus).orElse("")
        );
    }

    private String safeTrim(String value) {
        return value == null ? "" : value.trim();
    }

    private User findAssignableInCharge(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Selected In-Charge user was not found."));
        if (user.getRole() != Role.FACULTY && user.getRole() != Role.HOD) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "In-Charge must be a Faculty member or HOD.");
        }
        return user;
    }

    private void requireHod(User user) {
        if (user.getRole() != Role.HOD) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only HOD can manage agenda items.");
        }
    }
}
