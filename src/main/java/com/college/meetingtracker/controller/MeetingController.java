package com.college.meetingtracker.controller;

import com.college.meetingtracker.dto.MeetingRequest;
import com.college.meetingtracker.dto.MeetingResponse;
import com.college.meetingtracker.service.MeetingService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/meetings")
public class MeetingController {

    private final MeetingService meetingService;

    public MeetingController(MeetingService meetingService) {
        this.meetingService = meetingService;
    }

    @GetMapping
    public ResponseEntity<List<MeetingResponse>> getMeetings(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String department,
            @RequestParam(required = false) String meetingType,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate meetingDate) {
        return ResponseEntity.ok(meetingService.getMeetings(search, department, meetingType, meetingDate));
    }

    @GetMapping("/{meetingId}")
    public ResponseEntity<MeetingResponse> getMeeting(@PathVariable Long meetingId) {
        return ResponseEntity.ok(meetingService.getMeetingById(meetingId));
    }

    @PostMapping
    @PreAuthorize("hasRole('HOD')")
    public ResponseEntity<MeetingResponse> createMeeting(@Valid @RequestBody MeetingRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(meetingService.createMeeting(request));
    }

    @PutMapping("/{meetingId}")
    @PreAuthorize("hasRole('HOD')")
    public ResponseEntity<MeetingResponse> updateMeeting(@PathVariable Long meetingId,
                                                         @Valid @RequestBody MeetingRequest request) {
        return ResponseEntity.ok(meetingService.updateMeeting(meetingId, request));
    }

    @DeleteMapping("/{meetingId}")
    @PreAuthorize("hasRole('HOD')")
    public ResponseEntity<Map<String, String>> deleteMeeting(@PathVariable Long meetingId) {
        meetingService.deleteMeeting(meetingId);
        return ResponseEntity.ok(Map.of("message", "Meeting deleted successfully."));
    }
}
