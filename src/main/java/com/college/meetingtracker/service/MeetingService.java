package com.college.meetingtracker.service;

import com.college.meetingtracker.dto.MeetingRequest;
import com.college.meetingtracker.dto.MeetingResponse;
import com.college.meetingtracker.model.AgendaItem;
import com.college.meetingtracker.model.Meeting;
import com.college.meetingtracker.model.Role;
import com.college.meetingtracker.model.User;
import com.college.meetingtracker.repository.ActionItemRepository;
import com.college.meetingtracker.repository.AgendaItemRepository;
import com.college.meetingtracker.repository.MeetingRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;

@Service
public class MeetingService {

    public static final Set<String> ALLOWED_MEETING_TYPES = Set.of(
            "Principal + HOD Meeting",
            "HOD + Faculty Meeting",
            "Principal + HOD + Secretary Meeting"
    );

    public static final Set<String> ALLOWED_DEPARTMENTS = Set.of(
            "CSE(AI&ML)",
            "CSE",
            "AIDS",
            "ECE",
            "EEE"
    );

    private final MeetingRepository meetingRepository;
    private final AgendaItemRepository agendaItemRepository;
    private final ActionItemRepository actionItemRepository;
    private final AuthService authService;

    public MeetingService(MeetingRepository meetingRepository,
                          AgendaItemRepository agendaItemRepository,
                          ActionItemRepository actionItemRepository,
                          AuthService authService) {
        this.meetingRepository = meetingRepository;
        this.agendaItemRepository = agendaItemRepository;
        this.actionItemRepository = actionItemRepository;
        this.authService = authService;
    }

    @Transactional(readOnly = true)
    public List<MeetingResponse> getMeetings(String search, String department, String meetingType, LocalDate meetingDate) {
        String normalizedSearch = search == null ? "" : search.trim().toLowerCase();
        String normalizedDept = department == null ? "" : normalizeDepartment(department);
        String normalizedType = meetingType == null ? "" : meetingType.trim();

        return meetingRepository.findAllByOrderByMeetingDateDescMeetingTimeDescMeetingIdDesc()
                .stream()
                .filter(m -> normalizedSearch.isEmpty() || m.getMeetingTitle().toLowerCase().contains(normalizedSearch))
                .filter(m -> normalizedDept.isEmpty() || m.getDepartment().equalsIgnoreCase(normalizedDept))
                .filter(m -> normalizedType.isEmpty() || m.getMeetingType().equalsIgnoreCase(normalizedType))
                .filter(m -> meetingDate == null || meetingDate.equals(m.getMeetingDate()))
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public MeetingResponse getMeetingById(Long meetingId) {
        return toResponse(findMeeting(meetingId));
    }

    @Transactional
    public MeetingResponse createMeeting(MeetingRequest request) {
        User currentUser = authService.getCurrentUser();
        requireHod(currentUser);
        String dept = normalizeDepartment(request.department());
        validateMeetingFields(request.meetingType(), dept);

        Meeting meeting = new Meeting();
        meeting.setMeetingTitle(request.meetingTitle().trim());
        meeting.setMeetingType(request.meetingType().trim());
        meeting.setDepartment(dept);
        meeting.setMeetingDate(request.meetingDate());
        meeting.setMeetingTime(request.meetingTime());
        meeting.setVenue(request.venue().trim());
        meeting.setCreatedBy(currentUser);

        String firstAgenda = findFirstNonBlank(request.agendas());
        if (firstAgenda != null) {
            meeting.setDefaultAgenda(firstAgenda);
        }

        Meeting saved = meetingRepository.save(meeting);
        saveInitialAgendas(saved, request.agendas());
        return toResponse(saved);
    }

    @Transactional
    public MeetingResponse updateMeeting(Long meetingId, MeetingRequest request) {
        User currentUser = authService.getCurrentUser();
        requireHod(currentUser);
        String dept = normalizeDepartment(request.department());
        validateMeetingFields(request.meetingType(), dept);

        Meeting meeting = findMeeting(meetingId);
        meeting.setMeetingTitle(request.meetingTitle().trim());
        meeting.setMeetingType(request.meetingType().trim());
        meeting.setDepartment(dept);
        meeting.setMeetingDate(request.meetingDate());
        meeting.setMeetingTime(request.meetingTime());
        meeting.setVenue(request.venue().trim());

        String firstAgenda = findFirstNonBlank(request.agendas());
        if ((meeting.getDefaultAgenda() == null || meeting.getDefaultAgenda().isBlank()) && firstAgenda != null) {
            meeting.setDefaultAgenda(firstAgenda);
        }

        Meeting saved = meetingRepository.save(meeting);
        saveInitialAgendas(saved, request.agendas());
        return toResponse(saved);
    }

    private String findFirstNonBlank(List<String> lines) {
        if (lines == null) return null;
        for (String line : lines) {
            if (line != null && !line.isBlank()) {
                return line.trim();
            }
        }
        return null;
    }

    private void saveInitialAgendas(Meeting meeting, List<String> agendaLines) {
        if (agendaLines == null || agendaLines.isEmpty()) {
            return;
        }
        for (String line : agendaLines) {
            if (line == null || line.isBlank()) {
                continue;
            }
            AgendaItem item = new AgendaItem();
            item.setMeeting(meeting);
            item.setAgendaTitle(line.trim());
            item.setDiscussion("");
            item.setActionPlanned("");
            item.setInCharge(null);
            agendaItemRepository.save(item);
        }
    }

    @Transactional
    public void deleteMeeting(Long meetingId) {
        User currentUser = authService.getCurrentUser();
        requireHod(currentUser);
        Meeting meeting = findMeeting(meetingId);
        meetingRepository.delete(meeting);
    }

    public Meeting findMeeting(Long meetingId) {
        return meetingRepository.findById(meetingId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Meeting not found"));
    }

    public MeetingResponse toResponse(Meeting m) {
        long agendaCount = agendaItemRepository.countByMeeting_MeetingId(m.getMeetingId());
        long assignedTaskCount = actionItemRepository.countByMeeting_MeetingId(m.getMeetingId());
        String defaultAgenda = m.getDefaultAgenda();
        if (defaultAgenda == null || defaultAgenda.isBlank()) {
            List<AgendaItem> items = agendaItemRepository.findByMeeting_MeetingIdOrderByAgendaIdAsc(m.getMeetingId());
            if (!items.isEmpty()) {
                defaultAgenda = items.get(0).getAgendaTitle();
            } else {
                defaultAgenda = "";
            }
        }
        return new MeetingResponse(
                m.getMeetingId(),
                m.getMeetingTitle(),
                m.getMeetingType(),
                m.getDepartment(),
                m.getMeetingDate(),
                m.getMeetingTime(),
                m.getVenue(),
                defaultAgenda,
                m.getCreatedBy().getUserId(),
                m.getCreatedBy().getName(),
                agendaCount,
                assignedTaskCount
        );
    }

    private String normalizeDepartment(String department) {
        if (department == null) return "";
        String d = department.trim();
        if (d.equalsIgnoreCase("CSE (AI & ML)") || d.equalsIgnoreCase("CSE(AI & ML)") || d.equalsIgnoreCase("CSE(AI&ML)")) {
            return "CSE(AI&ML)";
        }
        return d;
    }

    private void validateMeetingFields(String meetingType, String department) {
        if (!ALLOWED_MEETING_TYPES.contains(meetingType.trim())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Invalid meeting type. Allowed types: " + String.join(", ", ALLOWED_MEETING_TYPES));
        }
        if (!ALLOWED_DEPARTMENTS.contains(department)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Invalid department. Allowed departments: " + String.join(", ", ALLOWED_DEPARTMENTS));
        }
    }

    private void requireHod(User user) {
        if (user.getRole() != Role.HOD) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only HOD can manage meetings.");
        }
    }
}
