package com.debugdna.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.List;

public class AnalysisDtos {

    public record AnalyzeCodeRequest(
        @NotBlank(message = "Program title is required")
        @Size(max = 160, message = "Title cannot exceed 160 characters")
        String title,

        @NotBlank(message = "Java source code cannot be empty")
        @Size(max = 50000, message = "Source code exceeds the 50,000 character safety limit")
        String sourceCode
    ) {}

    public record DiagnosticDetail(
        int lineNumber,
        int columnNumber,
        String severity,
        String category,
        String compilerCode,
        String rawMessage,
        String friendlyExplanation,
        String conceptSummary
    ) {}

    public record HintStep(
        int level,
        String title,
        String content
    ) {}

    public record TestCaseSuggestion(
        String type,
        String name,
        String input,
        String expectedBehavior,
        String checksWhat
    ) {}

    public record SubmissionAnalysisResponse(
        Long id,
        String title,
        String sourceCode,
        String status,
        String primaryCategory,
        int errorCount,
        int healthScore,
        String analysisMode,
        String summary,
        List<DiagnosticDetail> diagnostics,
        List<HintStep> hints,
        String solutionExplanation,
        List<TestCaseSuggestion> testCases,
        String createdAt
    ) {}

    public record SubmissionSummaryItem(
        Long id,
        String title,
        String status,
        String primaryCategory,
        int errorCount,
        int healthScore,
        String analysisMode,
        String createdAt
    ) {}

    public record CategoryCount(
        String category,
        long count,
        double percentage
    ) {}

    public record TrendPoint(
        String label,
        int healthScore,
        int errorCount,
        String status
    ) {}

    public record AnalyticsSummaryResponse(
        long totalSubmissions,
        long cleanSubmissions,
        double averageHealthScore,
        String mostCommonCategory,
        List<CategoryCount> categoryBreakdown,
        List<TrendPoint> improvementTrend,
        List<SubmissionSummaryItem> recentSubmissions
    ) {}
}
