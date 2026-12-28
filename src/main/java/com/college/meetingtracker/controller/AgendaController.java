package com.college.meetingtracker.controller;

import com.college.meetingtracker.dto.AgendaRequest;
import com.college.meetingtracker.dto.AgendaResponse;
import com.college.meetingtracker.service.AgendaService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/agendas")
public class AgendaController {

    private final AgendaService agendaService;

    public AgendaController(AgendaService agendaService) {
        this.agendaService = agendaService;
    }

    @GetMapping("/meeting/{meetingId}")
    public ResponseEntity<List<AgendaResponse>> getAgendasByMeeting(@PathVariable Long meetingId) {
        return ResponseEntity.ok(agendaService.getAgendasByMeeting(meetingId));
    }

    @GetMapping("/{agendaId}")
    public ResponseEntity<AgendaResponse> getAgenda(@PathVariable Long agendaId) {
        return ResponseEntity.ok(agendaService.getAgendaById(agendaId));
    }

    @PostMapping
    @PreAuthorize("hasRole('HOD')")
    public ResponseEntity<AgendaResponse> createAgenda(@Valid @RequestBody AgendaRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(agendaService.createAgenda(request));
    }

    @PutMapping("/{agendaId}")
    @PreAuthorize("hasRole('HOD')")
    public ResponseEntity<AgendaResponse> updateAgenda(@PathVariable Long agendaId,
                                                       @Valid @RequestBody AgendaRequest request) {
        return ResponseEntity.ok(agendaService.updateAgenda(agendaId, request));
    }

    @DeleteMapping("/{agendaId}")
    @PreAuthorize("hasRole('HOD')")
    public ResponseEntity<Map<String, String>> deleteAgenda(@PathVariable Long agendaId) {
        agendaService.deleteAgenda(agendaId);
        return ResponseEntity.ok(Map.of("message", "Agenda item deleted successfully."));
    }
}
