package com.debugdna.service;

import com.debugdna.dto.AnalysisDtos.*;
import com.debugdna.entity.CodeSubmission;
import com.debugdna.entity.DiagnosticIssue;
import com.debugdna.entity.User;
import com.debugdna.exception.GlobalExceptionHandler.ApiException;
import com.debugdna.repository.CodeSubmissionRepository;
import com.debugdna.service.JavaCompilerDiagnosticService.RawCompilerDiagnostic;
import com.debugdna.service.OptionalAiEnhancerService.EnhancementOutcome;
import com.debugdna.service.RuleBasedAnalyzerService.RuleAnalysisResult;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Service
public class AnalysisService {

    private record StoredAnalysisPayload(
            String summary,
            List<DiagnosticDetail> diagnostics,
            List<HintStep> hints,
            String solutionExplanation,
            List<TestCaseSuggestion> testCases
    ) {}

    private final JavaCompilerDiagnosticService compilerService;
    private final RuleBasedAnalyzerService ruleAnalyzer;
    private final OptionalAiEnhancerService aiEnhancer;
    private final CodeSubmissionRepository submissionRepo;
    private final ObjectMapper objectMapper;

    public AnalysisService(
            JavaCompilerDiagnosticService compilerService,
            RuleBasedAnalyzerService ruleAnalyzer,
            OptionalAiEnhancerService aiEnhancer,
            CodeSubmissionRepository submissionRepo,
            ObjectMapper objectMapper) {
        this.compilerService = compilerService;
        this.ruleAnalyzer = ruleAnalyzer;
        this.aiEnhancer = aiEnhancer;
        this.submissionRepo = submissionRepo;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public SubmissionAnalysisResponse analyzeAndSave(User user, AnalyzeCodeRequest req) {
        String source = req.sourceCode();
        List<RawCompilerDiagnostic> compilerDiags = compilerService.compileInMemory(source);
        RuleAnalysisResult baseline = ruleAnalyzer.analyze(source, compilerDiags);
        EnhancementOutcome aiOutcome = aiEnhancer.tryEnhance(source, baseline);

        StoredAnalysisPayload payload = new StoredAnalysisPayload(
                baseline.summary(),
                baseline.diagnostics(),
                baseline.hints(),
                aiOutcome.enhancedExplanation(),
                baseline.testCases()
        );

        CodeSubmission sub = new CodeSubmission();
        sub.setUser(user);
        sub.setTitle(req.title().trim());
        sub.setSourceCode(source);
        sub.setStatus(baseline.status());
        sub.setPrimaryCategory(baseline.primaryCategory());
        sub.setErrorCount(baseline.diagnostics().size());
        sub.setHealthScore(baseline.healthScore());
        sub.setAnalysisMode(aiOutcome.mode());
        sub.setAnalysisJson(serializePayload(payload));

        for (DiagnosticDetail d : baseline.diagnostics()) {
            DiagnosticIssue issue = new DiagnosticIssue();
            issue.setSubmission(sub);
            issue.setLineNumber(d.lineNumber());
            issue.setColumnNumber(d.columnNumber());
            issue.setSeverity(d.severity());
            issue.setCategory(d.category());
            issue.setCompilerCode(d.compilerCode());
            issue.setRawMessage(d.rawMessage());
            issue.setFriendlyExplanation(d.friendlyExplanation());
            issue.setConceptSummary(d.conceptSummary());
            sub.getIssues().add(issue);
        }

        CodeSubmission saved = submissionRepo.save(sub);
        return toResponse(saved, payload);
    }

    @Transactional(readOnly = true)
    public List<SubmissionSummaryItem> getHistory(User user, String categoryFilter) {
        return submissionRepo.findByUserIdOrderByCreatedAtDesc(user.getId()).stream()
                .filter(s -> categoryFilter == null || categoryFilter.isBlank()
                        || "ALL".equalsIgnoreCase(categoryFilter)
                        || s.getPrimaryCategory().equalsIgnoreCase(categoryFilter))
                .map(this::toSummary)
                .toList();
    }

    @Transactional(readOnly = true)
    public SubmissionAnalysisResponse getSubmissionDetail(User user, Long submissionId) {
        CodeSubmission sub = submissionRepo.findByIdAndUserId(submissionId, user.getId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Submission not found."));
        return toResponse(sub, deserializePayload(sub.getAnalysisJson()));
    }

    @Transactional
    public void deleteSubmission(User user, Long submissionId) {
        CodeSubmission sub = submissionRepo.findByIdAndUserId(submissionId, user.getId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Submission not found."));
        submissionRepo.delete(sub);
    }

    @Transactional(readOnly = true)
    public AnalyticsSummaryResponse getAnalytics(User user) {
        List<CodeSubmission> all = submissionRepo.findByUserIdOrderByCreatedAtDesc(user.getId());
        long total = all.size();
        long clean = all.stream().filter(s -> "CLEAN".equals(s.getStatus())).count();
        double avgScore = all.stream().mapToInt(CodeSubmission::getHealthScore).average().orElse(0.0);

        Map<String, Long> categoryCounts = new LinkedHashMap<>();
        for (CodeSubmission sub : all) {
            if (!"CLEAN".equals(sub.getStatus())) {
                categoryCounts.merge(sub.getPrimaryCategory(), 1L, Long::sum);
            }
        }

        long totalIssuesSubs = categoryCounts.values().stream().mapToLong(Long::longValue).sum();
        List<CategoryCount> breakdown = categoryCounts.entrySet().stream()
                .sorted(Map.Entry.<String, Long>comparingByValue().reversed())
                .map(e -> new CategoryCount(
                        e.getKey(),
                        e.getValue(),
                        totalIssuesSubs == 0 ? 0.0 : Math.round((e.getValue() * 1000.0) / totalIssuesSubs) / 10.0
                ))
                .toList();

        String mostCommon = breakdown.isEmpty() ? "None yet" : breakdown.get(0).category();

        List<CodeSubmission> chronological = new ArrayList<>(all);
        Collections.reverse(chronological);
        int startIdx = Math.max(0, chronological.size() - 10);
        List<TrendPoint> trend = new ArrayList<>();
        for (int i = startIdx; i < chronological.size(); i++) {
            CodeSubmission s = chronological.get(i);
            String shortTitle = s.getTitle().length() > 14 ? s.getTitle().substring(0, 14) + ".." : s.getTitle();
            trend.add(new TrendPoint(shortTitle, s.getHealthScore(), s.getErrorCount(), s.getStatus()));
        }

        List<SubmissionSummaryItem> recent = all.stream().limit(5).map(this::toSummary).toList();

        return new AnalyticsSummaryResponse(
                total,
                clean,
                Math.round(avgScore * 10.0) / 10.0,
                mostCommon,
                breakdown,
                trend,
                recent
        );
    }

    private SubmissionSummaryItem toSummary(CodeSubmission sub) {
        return new SubmissionSummaryItem(
                sub.getId(),
                sub.getTitle(),
                sub.getStatus(),
                sub.getPrimaryCategory(),
                sub.getErrorCount(),
                sub.getHealthScore(),
                sub.getAnalysisMode(),
                sub.getCreatedAt().toString()
        );
    }

    private SubmissionAnalysisResponse toResponse(CodeSubmission sub, StoredAnalysisPayload p) {
        return new SubmissionAnalysisResponse(
                sub.getId(),
                sub.getTitle(),
                sub.getSourceCode(),
                sub.getStatus(),
                sub.getPrimaryCategory(),
                sub.getErrorCount(),
                sub.getHealthScore(),
                sub.getAnalysisMode(),
                p.summary(),
                p.diagnostics(),
                p.hints(),
                p.solutionExplanation(),
                p.testCases(),
                sub.getCreatedAt().toString()
        );
    }

    private String serializePayload(StoredAnalysisPayload payload) {
        try {
            return objectMapper.writeValueAsString(payload);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Failed to serialize analysis payload", e);
        }
    }

    private StoredAnalysisPayload deserializePayload(String json) {
        try {
            return objectMapper.readValue(json, StoredAnalysisPayload.class);
        } catch (JsonProcessingException e) {
            return new StoredAnalysisPayload("Analysis summary unavailable.", List.of(), List.of(), "", List.of());
        }
    }
}
