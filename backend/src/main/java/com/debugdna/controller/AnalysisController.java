package com.debugdna.controller;

import com.debugdna.dto.AnalysisDtos.*;
import com.debugdna.entity.User;
import com.debugdna.service.AnalysisService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class AnalysisController {

    private final AnalysisService analysisService;

    public AnalysisController(AnalysisService analysisService) {
        this.analysisService = analysisService;
    }

    @GetMapping("/health")
    public ResponseEntity<Map<String, String>> health() {
        return ResponseEntity.ok(Map.of("status", "UP", "service", "DebugDNA API"));
    }

    @PostMapping("/submissions/analyze")
    public ResponseEntity<SubmissionAnalysisResponse> analyze(
            @AuthenticationPrincipal User user,
            @Valid @RequestBody AnalyzeCodeRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(analysisService.analyzeAndSave(user, request));
    }

    @GetMapping("/submissions")
    public ResponseEntity<List<SubmissionSummaryItem>> listHistory(
            @AuthenticationPrincipal User user,
            @RequestParam(required = false) String category) {
        return ResponseEntity.ok(analysisService.getHistory(user, category));
    }

    @GetMapping("/submissions/{id}")
    public ResponseEntity<SubmissionAnalysisResponse> getOne(
            @AuthenticationPrincipal User user,
            @PathVariable Long id) {
        return ResponseEntity.ok(analysisService.getSubmissionDetail(user, id));
    }

    @DeleteMapping("/submissions/{id}")
    public ResponseEntity<Void> deleteOne(
            @AuthenticationPrincipal User user,
            @PathVariable Long id) {
        analysisService.deleteSubmission(user, id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/analytics/summary")
    public ResponseEntity<AnalyticsSummaryResponse> analytics(@AuthenticationPrincipal User user) {
        return ResponseEntity.ok(analysisService.getAnalytics(user));
    }
}
