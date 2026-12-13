package com.debugdna.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "diagnostic_issues")
public class DiagnosticIssue {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "submission_id", nullable = false)
    private CodeSubmission submission;

    @Column(name = "line_number", nullable = false)
    private int lineNumber;

    @Column(name = "column_number", nullable = false)
    private int columnNumber = 1;

    @Column(nullable = false, length = 24)
    private String severity;

    @Column(nullable = false, length = 80)
    private String category;

    @Column(name = "compiler_code", length = 100)
    private String compilerCode;

    @Column(name = "raw_message", nullable = false, columnDefinition = "TEXT")
    private String rawMessage;

    @Column(name = "friendly_explanation", nullable = false, columnDefinition = "TEXT")
    private String friendlyExplanation;

    @Column(name = "concept_summary", nullable = false, columnDefinition = "TEXT")
    private String conceptSummary;

    public Long getId() { return id; }
    public CodeSubmission getSubmission() { return submission; }
    public void setSubmission(CodeSubmission submission) { this.submission = submission; }
    public int getLineNumber() { return lineNumber; }
    public void setLineNumber(int lineNumber) { this.lineNumber = lineNumber; }
    public int getColumnNumber() { return columnNumber; }
    public void setColumnNumber(int columnNumber) { this.columnNumber = columnNumber; }
    public String getSeverity() { return severity; }
    public void setSeverity(String severity) { this.severity = severity; }
    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }
    public String getCompilerCode() { return compilerCode; }
    public void setCompilerCode(String compilerCode) { this.compilerCode = compilerCode; }
    public String getRawMessage() { return rawMessage; }
    public void setRawMessage(String rawMessage) { this.rawMessage = rawMessage; }
    public String getFriendlyExplanation() { return friendlyExplanation; }
    public void setFriendlyExplanation(String friendlyExplanation) { this.friendlyExplanation = friendlyExplanation; }
    public String getConceptSummary() { return conceptSummary; }
    public void setConceptSummary(String conceptSummary) { this.conceptSummary = conceptSummary; }
}
