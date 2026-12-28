package com.college.meetingtracker.controller;

import com.college.meetingtracker.dto.ActionItemResponse;
import com.college.meetingtracker.dto.StatusUpdateRequest;
import com.college.meetingtracker.service.ActionItemService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/actions")
public class ActionItemController {

    private final ActionItemService actionItemService;

    public ActionItemController(ActionItemService actionItemService) {
        this.actionItemService = actionItemService;
    }

    @PostMapping("/assign/{agendaId}")
    @PreAuthorize("hasRole('HOD')")
    public ResponseEntity<ActionItemResponse> assignTaskFromAgenda(@PathVariable Long agendaId) {
        return ResponseEntity.status(HttpStatus.CREATED).body(actionItemService.assignTaskFromAgenda(agendaId));
    }

    @GetMapping
    public ResponseEntity<List<ActionItemResponse>> getTasks(
            @RequestParam(required = false) Long meetingId,
            @RequestParam(required = false) Long facultyId,
            @RequestParam(required = false) String status) {
        return ResponseEntity.ok(actionItemService.getTasks(meetingId, facultyId, status));
    }

    @GetMapping("/meeting/{meetingId}")
    public ResponseEntity<List<ActionItemResponse>> getTasksByMeeting(@PathVariable Long meetingId) {
        return ResponseEntity.ok(actionItemService.getTasksByMeeting(meetingId));
    }

    @GetMapping("/faculty/{facultyId}")
    public ResponseEntity<List<ActionItemResponse>> getTasksByFaculty(@PathVariable Long facultyId) {
        return ResponseEntity.ok(actionItemService.getTasksByFaculty(facultyId));
    }

    @PutMapping("/{actionId}/status")
    @PreAuthorize("hasAnyRole('HOD', 'FACULTY')")
    public ResponseEntity<ActionItemResponse> updateStatusPut(@PathVariable Long actionId,
                                                              @Valid @RequestBody StatusUpdateRequest request) {
        return ResponseEntity.ok(actionItemService.updateFinalStatus(actionId, request));
    }

    @PatchMapping("/{actionId}/status")
    @PreAuthorize("hasAnyRole('HOD', 'FACULTY')")
    public ResponseEntity<ActionItemResponse> updateStatusPatch(@PathVariable Long actionId,
                                                                @Valid @RequestBody StatusUpdateRequest request) {
        return ResponseEntity.ok(actionItemService.updateFinalStatus(actionId, request));
    }
}
