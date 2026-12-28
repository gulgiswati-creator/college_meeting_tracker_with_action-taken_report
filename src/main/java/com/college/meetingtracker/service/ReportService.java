package com.college.meetingtracker.service;

import com.college.meetingtracker.dto.AtrReportDto;
import com.college.meetingtracker.dto.AtrRowDto;
import com.college.meetingtracker.dto.MomReportDto;
import com.college.meetingtracker.model.ActionItem;
import com.college.meetingtracker.model.AgendaItem;
import com.college.meetingtracker.model.Meeting;
import com.college.meetingtracker.repository.ActionItemRepository;
import com.college.meetingtracker.repository.AgendaItemRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
public class ReportService {

    public static final String SOCIETY_HEADING = "GEETHA SHISHU SHIKSHANA SANGHA (R)";
    public static final String TRUST_LINE = "A UNIT OF SRI SHARDA PEETHAM, SRINGERI";
    public static final String COLLEGE_NAME = "GSSS INSTITUTE OF ENGINEERING AND TECHNOLOGY FOR WOMEN, MYSURU";
    public static final String DEPARTMENT_HEADING = "Department of CSE(AI&ML)";

    private final MeetingService meetingService;
    private final AgendaItemRepository agendaItemRepository;
    private final ActionItemRepository actionItemRepository;

    public ReportService(MeetingService meetingService,
                         AgendaItemRepository agendaItemRepository,
                         ActionItemRepository actionItemRepository) {
        this.meetingService = meetingService;
        this.agendaItemRepository = agendaItemRepository;
        this.actionItemRepository = actionItemRepository;
    }

    @Transactional(readOnly = true)
    public MomReportDto generateMom(Long meetingId) {
        Meeting meeting = meetingService.findMeeting(meetingId);
        List<AgendaItem> agendas = agendaItemRepository.findByMeeting_MeetingIdOrderByAgendaIdAsc(meetingId);

        List<MomReportDto.MomItemDto> items = new ArrayList<>();
        List<String> decisions = new ArrayList<>();
        int assignedCount = 0;
        int updatedCount = 0;

        for (int i = 0; i < agendas.size(); i++) {
            AgendaItem agenda = agendas.get(i);
            Optional<ActionItem> actionOpt = actionItemRepository.findByAgendaItem_AgendaId(agenda.getAgendaId());
            boolean assigned = actionOpt.isPresent();
            String finalStatus = actionOpt.map(ActionItem::getFinalStatus).orElse("");
            String discussion = agenda.getDiscussion() == null ? "" : agenda.getDiscussion();
            String actionPlanned = agenda.getActionPlanned() == null ? "" : agenda.getActionPlanned();
            String inChargeName = agenda.getInCharge() == null ? "" : agenda.getInCharge().getName();

            if (assigned) {
                assignedCount++;
            }
            if (!finalStatus.isBlank()) {
                updatedCount++;
            }

            items.add(new MomReportDto.MomItemDto(
                    i + 1,
                    agenda.getAgendaId(),
                    agenda.getAgendaTitle(),
                    discussion,
                    actionPlanned,
                    inChargeName,
                    assigned,
                    finalStatus.isBlank() ? "" : "UPDATED",
                    finalStatus
            ));

            StringBuilder decision = new StringBuilder(agenda.getAgendaTitle());
            if (!actionPlanned.isBlank()) {
                decision.append(": ").append(actionPlanned);
            } else if (!discussion.isBlank()) {
                decision.append(": ").append(discussion);
            }
            if (!inChargeName.isBlank()) {
                decision.append(" (In-Charge: ").append(inChargeName).append(")");
            }
            decisions.add(decision.toString());
        }

        String summary = agendas.isEmpty()
                ? "No agenda items have been recorded for this meeting yet."
                : String.format("Total %d agenda item(s) discussed in this %s for %s. %d task(s) assigned and %d final status update(s) recorded.",
                agendas.size(), meeting.getMeetingType(), meeting.getDepartment(), assignedCount, updatedCount);

        return new MomReportDto(
                SOCIETY_HEADING,
                TRUST_LINE,
                COLLEGE_NAME,
                DEPARTMENT_HEADING,
                meeting.getMeetingId(),
                meeting.getMeetingTitle(),
                meeting.getMeetingType(),
                meeting.getDepartment(),
                meeting.getMeetingDate(),
                meeting.getMeetingTime(),
                meeting.getVenue(),
                meeting.getCreatedBy().getName(),
                items,
                decisions,
                summary
        );
    }

    @Transactional(readOnly = true)
    public AtrReportDto generateAtr(Long meetingId) {
        Meeting meeting = meetingService.findMeeting(meetingId);
        List<AgendaItem> agendas = agendaItemRepository.findByMeeting_MeetingIdOrderByAgendaIdAsc(meetingId);

        List<AtrRowDto> rows = new ArrayList<>();
        for (int i = 0; i < agendas.size(); i++) {
            AgendaItem agenda = agendas.get(i);
            Optional<ActionItem> actionOpt = actionItemRepository.findByAgendaItem_AgendaId(agenda.getAgendaId());

            String finalStatus = actionOpt.map(ActionItem::getFinalStatus).orElse("");
            String discussion = agenda.getDiscussion() == null ? "" : agenda.getDiscussion();
            String actionPlanned = agenda.getActionPlanned() == null ? "" : agenda.getActionPlanned();
            String inChargeName = agenda.getInCharge() == null ? "" : agenda.getInCharge().getName();

            rows.add(new AtrRowDto(
                    i + 1,
                    agenda.getAgendaId(),
                    agenda.getAgendaTitle(),
                    discussion,
                    actionPlanned,
                    inChargeName,
                    finalStatus.isBlank() ? "" : "UPDATED",
                    finalStatus
            ));
        }

        String heading = "ACTION TAKEN REPORT OF " + meeting.getMeetingTitle().toUpperCase();
        return new AtrReportDto(
                SOCIETY_HEADING,
                TRUST_LINE,
                COLLEGE_NAME,
                DEPARTMENT_HEADING,
                heading,
                meeting.getMeetingId(),
                meeting.getMeetingTitle(),
                meeting.getMeetingType(),
                meeting.getDepartment(),
                meeting.getMeetingDate(),
                meeting.getMeetingTime(),
                meeting.getVenue(),
                rows
        );
    }
}
