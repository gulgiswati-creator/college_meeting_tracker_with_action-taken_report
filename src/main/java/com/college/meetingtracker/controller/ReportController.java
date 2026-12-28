package com.college.meetingtracker.controller;

import com.college.meetingtracker.dto.AtrReportDto;
import com.college.meetingtracker.dto.MomReportDto;
import com.college.meetingtracker.service.ReportService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/reports")
public class ReportController {

    private final ReportService reportService;

    public ReportController(ReportService reportService) {
        this.reportService = reportService;
    }

    @GetMapping("/mom/{meetingId}")
    public ResponseEntity<MomReportDto> getMomReport(@PathVariable Long meetingId) {
        return ResponseEntity.ok(reportService.generateMom(meetingId));
    }

    @GetMapping("/atr/{meetingId}")
    public ResponseEntity<AtrReportDto> getAtrReport(@PathVariable Long meetingId) {
        return ResponseEntity.ok(reportService.generateAtr(meetingId));
    }
}
