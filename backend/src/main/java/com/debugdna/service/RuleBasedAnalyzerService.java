package com.debugdna.service;

import com.debugdna.dto.AnalysisDtos.*;
import com.debugdna.service.JavaCompilerDiagnosticService.RawCompilerDiagnostic;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class RuleBasedAnalyzerService {

    public record RuleAnalysisResult(
            String status,
            String primaryCategory,
            int healthScore,
            String summary,
            List<DiagnosticDetail> diagnostics,
            List<HintStep> hints,
            String solutionExplanation,
            List<TestCaseSuggestion> testCases
    ) {}

    private static final Pattern STRING_EQ_PATTERN = Pattern.compile(
            "(\"[^\"]*\"\\s*(?:==|!=)\\s*[A-Za-z_][A-Za-z0-9_]*|[A-Za-z_][A-Za-z0-9_]*\\s*(?:==|!=)\\s*\"[^\"]*\")"
    );
    private static final Pattern ASSIGN_IN_IF_PATTERN = Pattern.compile("\\bif\\s*\\([^=!<>&|]+=[^=][^)]*\\)");
    private static final Pattern OFF_BY_ONE_PATTERN = Pattern.compile("<=\\s*[A-Za-z_][A-Za-z0-9_.]*\\.length(?:\\(\\))?");
    private static final Pattern NULL_ASSIGN_PATTERN = Pattern.compile("\\b([A-Za-z_][A-Za-z0-9_]*)\\s*=\\s*null\\s*;");
    private static final Pattern INT_DIV_DOUBLE_PATTERN = Pattern.compile("\\bdouble\\s+[A-Za-z_][A-Za-z0-9_]*\\s*=\\s*\\d+\\s*/\\s*\\d+\\s*;");
    private static final Pattern EMPTY_CATCH_PATTERN = Pattern.compile("catch\\s*\\([^)]+\\)\\s*\\{\\s*\\}");
    private static final Pattern SCANNER_DECL_PATTERN = Pattern.compile("\\bScanner\\s+([A-Za-z_][A-Za-z0-9_]*)\\s*=\\s*new\\s+Scanner");

    public RuleAnalysisResult analyze(String sourceCode, List<RawCompilerDiagnostic> compilerDiags) {
        List<DiagnosticDetail> details = new ArrayList<>();

        for (RawCompilerDiagnostic raw : compilerDiags) {
            details.add(translateCompilerDiagnostic(raw));
        }

        // Static heuristic checks for beginner logic/runtime mistakes (safe, zero execution)
        runStaticBugDetectors(sourceCode, details);

        long errorCount = details.stream().filter(d -> "ERROR".equals(d.severity())).count();
        long warningCount = details.stream().filter(d -> "WARNING".equals(d.severity())).count();

        String status;
        if (errorCount > 0) {
            status = "ERROR";
        } else if (warningCount > 0) {
            status = "WARNING";
        } else {
            status = "CLEAN";
        }

        String primaryCategory = determinePrimaryCategory(details);
        int healthScore = (int) Math.max(15, 100 - (errorCount * 22) - (warningCount * 10));
        String summary = buildSummary(status, details, primaryCategory);
        List<HintStep> hints = buildProgressiveHints(details, status);
        String solutionExplanation = buildSolutionExplanation(details, status);
        List<TestCaseSuggestion> testCases = buildTestCases(sourceCode, details);

        return new RuleAnalysisResult(
                status, primaryCategory, healthScore, summary,
                details, hints, solutionExplanation, testCases
        );
    }

    private DiagnosticDetail translateCompilerDiagnostic(RawCompilerDiagnostic raw) {
        String msg = raw.message() != null ? raw.message() : "";
        String lower = msg.toLowerCase(Locale.ROOT);

        String category = "Compilation Error";
        String friendly = msg;
        String concept = "Java compiles source code into bytecode before running it, catching syntax and type violations early.";

        if (lower.contains("';' expected") || lower.contains("expected")) {
            category = "Syntax Error";
            friendly = "Java expected a syntax token here (most commonly a missing semicolon `;`, closing parenthesis `)`, or brace `}`). Check the end of line "
                    + raw.lineNumber() + " and the line directly above it.";
            concept = "Every Java statement must end with `;`, and every opening `(`, `{`, or `[` must have a matching closing pair.";
        } else if (lower.contains("cannot find symbol")) {
            category = "Undeclared Symbol";
            friendly = "Java cannot recognize a variable, method, or class name on line " + raw.lineNumber()
                    + ". This usually happens due to a typo, wrong capitalization (Java is case-sensitive), a missing import, or using a variable outside its `{ }` scope.";
            concept = "Identifiers in Java must be declared or imported before use, and variable names are case-sensitive (`total` != `Total`).";
        } else if (lower.contains("incompatible types")) {
            category = "Type Mismatch";
            friendly = "You are trying to store or return a value whose data type does not match what Java expects (for example, assigning a `String` or `double` into an `int`).";
            concept = "Java is statically typed: every variable and expression has a fixed type verified at compile time.";
        } else if (lower.contains("missing return statement") || lower.contains("unreachable statement")) {
            category = "Control Flow & Return";
            friendly = lower.contains("missing return")
                    ? "Your method promises to return a value, but at least one execution path (such as an `else` branch) finishes without a `return` statement."
                    : "A line of code after `return`, `break`, or `continue` can never be reached.";
            concept = "Non-`void` methods must guarantee a `return` value on EVERY possible path through `if`/`else` and loops.";
        } else if (lower.contains("might not have been initialized")) {
            category = "Uninitialized Variable";
            friendly = "A local variable is being read before Java can prove a value was assigned to it on every path.";
            concept = "Local variables in Java do not receive default values; initialize them before reading.";
        } else if (lower.contains("reached end of file while parsing")) {
            category = "Syntax Error";
            friendly = "Java reached the end of your file while still looking for a closing curly brace `}`. Count your opening `{` and closing `}` braces.";
            concept = "Classes, methods, and blocks must be balanced with matching `{` and `}` braces.";
        } else if (lower.contains("should be declared in a file named")) {
            category = "Class Structure";
            friendly = "Your `public class` name must match the Java file name (or check your class declaration spelling).";
            concept = "In Java, a top-level `public class Foo` must live in `Foo.java`.";
        } else if (lower.contains("non-static") && lower.contains("static context")) {
            category = "Static Context";
            friendly = "You are calling an instance variable or non-static method directly from `main` (which is `static`). Either create an object with `new` or mark the helper `static`.";
            concept = "`static` methods belong to the class itself and cannot access instance members without an object reference.";
        }

        return new DiagnosticDetail(
                raw.lineNumber(),
                raw.columnNumber(),
                raw.severity(),
                category,
                raw.code(),
                msg,
                friendly,
                concept
        );
    }

    private void runStaticBugDetectors(String sourceCode, List<DiagnosticDetail> details) {
        String[] lines = sourceCode.split("\\R", -1);
        Set<String> nullVars = new HashSet<>();
        String scannerVar = null;
        boolean hasWhileTrue = false;
        boolean hasLoopExit = false;
        int whileTrueLine = 1;

        for (int i = 0; i < lines.length; i++) {
            int lineNum = i + 1;
            String line = lines[i];
            String trimmed = line.trim();
            if (trimmed.startsWith("//") || trimmed.startsWith("/*") || trimmed.startsWith("*")) {
                continue;
            }

            if (STRING_EQ_PATTERN.matcher(line).find()) {
                details.add(new DiagnosticDetail(
                        lineNum, Math.max(1, line.indexOf("==") + 1), "WARNING",
                        "String Equality", "debugdna.string.equals",
                        "Using `==` or `!=` to compare Strings",
                        "On line " + lineNum + ", you are comparing Strings with `==` instead of `.equals()`. In Java, `==` checks whether two variables point to the exact same object in memory, not whether their text matches.",
                        "Use `str1.equals(str2)` (or `\"expected\".equals(str1)` to also guard against null) when comparing String contents."
                ));
            }

            if (ASSIGN_IN_IF_PATTERN.matcher(line).find()) {
                details.add(new DiagnosticDetail(
                        lineNum, Math.max(1, line.indexOf("=") + 1), "WARNING",
                        "Assignment in Condition", "debugdna.assign.condition",
                        "Single `=` assignment inside conditional expression",
                        "On line " + lineNum + ", a single `=` appears inside an `if (...)` condition. Did you mean `==` for comparison?",
                        "`=` assigns a value, while `==` compares two values."
                ));
            }

            if (OFF_BY_ONE_PATTERN.matcher(line).find()) {
                details.add(new DiagnosticDetail(
                        lineNum, Math.max(1, line.indexOf("<=") + 1), "WARNING",
                        "Off-by-One Bounds", "debugdna.offbyone.length",
                        "Loop condition uses `<= .length`",
                        "On line " + lineNum + ", your loop uses `<= ...length`. Because Java array and String indices start at `0` and end at `length - 1`, using `<=` will throw `IndexOutOfBoundsException` on the final step.",
                        "Use `< array.length` or `< str.length()` so the index stays within `0` to `length - 1`."
                ));
            }

            Matcher nullMatcher = NULL_ASSIGN_PATTERN.matcher(line);
            if (nullMatcher.find()) {
                nullVars.add(nullMatcher.group(1));
            }
            for (String var : new HashSet<>(nullVars)) {
                if (!line.contains("= null") && line.matches(".*\\b" + Pattern.quote(var) + "\\.[A-Za-z_].*") && !line.contains("!= null")) {
                    details.add(new DiagnosticDetail(
                            lineNum, Math.max(1, line.indexOf(var) + 1), "WARNING",
                            "Null Safety", "debugdna.null.dereference",
                            "Potential NullPointerException on `" + var + "`",
                            "Variable `" + var + "` was set to `null` earlier and dereferenced on line " + lineNum + " without a null check. Calling a method on `null` crashes with `NullPointerException`.",
                            "Always initialize objects or check `if (" + var + " != null)` before calling methods on them."
                    ));
                    nullVars.remove(var);
                }
            }

            if (INT_DIV_DOUBLE_PATTERN.matcher(line).find()) {
                details.add(new DiagnosticDetail(
                        lineNum, Math.max(1, line.indexOf("/") + 1), "WARNING",
                        "Type Precision", "debugdna.integer.division",
                        "Integer division stored into a double",
                        "On line " + lineNum + ", dividing two whole integers (like `5 / 2`) performs integer division first (`2`) before converting to `double` (`2.0`).",
                        "Make at least one operand a `double` (e.g., `5.0 / 2` or `(double) a / b`) to preserve decimal precision."
                ));
            }

            if (EMPTY_CATCH_PATTERN.matcher(line).find()) {
                details.add(new DiagnosticDetail(
                        lineNum, Math.max(1, line.indexOf("catch") + 1), "WARNING",
                        "Error Handling", "debugdna.empty.catch",
                        "Empty catch block swallows exceptions",
                        "On line " + lineNum + ", your `catch` block is empty. Swallowing exceptions hides failures and makes debugging much harder.",
                        "Log or handle the exception meaningfully inside `catch` rather than leaving it empty."
                ));
            }

            Matcher scannerMatcher = SCANNER_DECL_PATTERN.matcher(line);
            if (scannerMatcher.find()) {
                scannerVar = scannerMatcher.group(1);
            }

            if (trimmed.contains("while (true)") || trimmed.contains("while(true)")) {
                hasWhileTrue = true;
                whileTrueLine = lineNum;
            }
            if (trimmed.contains("break;") || trimmed.contains("return")) {
                hasLoopExit = true;
            }
        }

        if (hasWhileTrue && !hasLoopExit) {
            details.add(new DiagnosticDetail(
                    whileTrueLine, 1, "WARNING",
                    "Control Flow & Return", "debugdna.infinite.loop",
                    "`while (true)` loop has no visible `break` or `return`",
                    "Your `while (true)` loop starting on line " + whileTrueLine + " has no `break` or `return` statement, so it may run forever.",
                    "Every `while (true)` loop needs a reachable exit condition using `break` or `return`."
            ));
        }

        if (scannerVar != null && !sourceCode.contains(scannerVar + ".close()") && !sourceCode.contains("try (Scanner")) {
            details.add(new DiagnosticDetail(
                    1, 1, "WARNING",
                    "Resource Hygiene", "debugdna.scanner.unclosed",
                    "`Scanner " + scannerVar + "` is never closed",
                    "You opened `Scanner " + scannerVar + "` without closing it or using try-with-resources. Closing I/O resources prevents resource leaks.",
                    "Prefer `try (Scanner sc = new Scanner(System.in)) { ... }` or call `sc.close()` when done."
            ));
        }
    }

    private String determinePrimaryCategory(List<DiagnosticDetail> details) {
        if (details.isEmpty()) return "Clean Code";
        return details.stream()
                .filter(d -> "ERROR".equals(d.severity()))
                .findFirst()
                .orElse(details.get(0))
                .category();
    }

    private String buildSummary(String status, List<DiagnosticDetail> details, String primaryCategory) {
        if ("CLEAN".equals(status)) {
            return "Your Java code compiled cleanly with zero compiler errors and no common beginner pitfalls detected.";
        }
        long errors = details.stream().filter(d -> "ERROR".equals(d.severity())).count();
        long warnings = details.stream().filter(d -> "WARNING".equals(d.severity())).count();
        return String.format(
                "Detected %d compilation error(s) and %d code-quality/logic warning(s). Primary focus area: %s.",
                errors, warnings, primaryCategory
        );
    }

    private List<HintStep> buildProgressiveHints(List<DiagnosticDetail> details, String status) {
        if ("CLEAN".equals(status)) {
            return List.of(
                    new HintStep(1, "Structure Check", "Your syntax and types are valid. Next, challenge your logic with boundary inputs."),
                    new HintStep(2, "Edge Case Mindset", "Test empty inputs, zero/negative values, and maximum sizes using the suggested test cases below."),
                    new HintStep(3, "Readability Polish", "Ensure variable names describe intent and helper methods stay focused on a single job.")
            );
        }

        DiagnosticDetail first = details.get(0);
        return List.of(
                new HintStep(1, "Where to Look First",
                        "Start at line " + first.lineNumber() + " (" + first.category() + "). Fix the earliest issue first because one syntax error often triggers cascading errors below it."),
                new HintStep(2, "Concept Behind the Bug",
                        first.conceptSummary()),
                new HintStep(3, "How to Fix It",
                        first.friendlyExplanation())
        );
    }

    private String buildSolutionExplanation(List<DiagnosticDetail> details, String status) {
        if ("CLEAN".equals(status)) {
            return "No repairs are needed for compilation or static safety rules. Run the suggested Normal, Boundary, and Edge test cases to verify runtime behavior.";
        }
        StringBuilder sb = new StringBuilder("To resolve the detected issues cleanly:\n");
        int count = Math.min(details.size(), 4);
        for (int i = 0; i < count; i++) {
            DiagnosticDetail d = details.get(i);
            sb.append(i + 1).append(". Line ").append(d.lineNumber())
              .append(" [").append(d.category()).append("]: ")
              .append(d.friendlyExplanation()).append("\n");
        }
        return sb.toString().trim();
    }

    private List<TestCaseSuggestion> buildTestCases(String sourceCode, List<DiagnosticDetail> details) {
        List<TestCaseSuggestion> tests = new ArrayList<>();
        String lower = sourceCode.toLowerCase(Locale.ROOT);

        if (lower.contains("[]") || lower.contains("list") || lower.contains("for")) {
            tests.add(new TestCaseSuggestion("NORMAL", "Typical Multi-Element Input", "arr = [4, 7, 2, 9]", "Processes all 4 elements without skipping index 0 or 3", "Verifies standard loop traversal and expected calculation"));
            tests.add(new TestCaseSuggestion("BOUNDARY", "Single-Element / Empty Collection", "arr = [] or arr = [5]", "Returns safe default or single element without IndexOutOfBoundsException", "Catches `<= length` off-by-one bugs and empty-array assumptions"));
        }
        if (lower.contains("string") || lower.contains(".equals")) {
            tests.add(new TestCaseSuggestion("NORMAL", "Runtime String Comparison", "input = new String(\"java\")", "Matches \"java\" accurately using `.equals()`", "Proves content comparison works even when String objects are not interned"));
            tests.add(new TestCaseSuggestion("EDGE", "Null or Blank String", "input = null or \"\"", "Handles missing text gracefully without NullPointerException", "Checks defensive null handling and empty-string edge behavior"));
        }
        if (lower.contains("/") || lower.contains("int ") || lower.contains("double ")) {
            tests.add(new TestCaseSuggestion("BOUNDARY", "Zero Denominator / Boundary Value", "a = 10, b = 0 (or 5 / 2)", "Guards against division by zero or checks decimal precision (2.5 vs 2.0)", "Detects integer truncation and ArithmeticException risks"));
        }
        if (tests.size() < 3) {
            tests.add(new TestCaseSuggestion("NORMAL", "Standard Happy Path", "Typical valid input values", "Produces expected output and exits cleanly", "Confirms baseline functionality matches requirements"));
            tests.add(new TestCaseSuggestion("BOUNDARY", "Minimum / Maximum Boundary", "0, 1, or Integer.MAX_VALUE", "Handles boundary values without overflow or wrong branch", "Checks `<` vs `<=` boundary comparisons"));
            tests.add(new TestCaseSuggestion("EDGE", "Unexpected / Null Input", "null, negative number, or whitespace", "Fails safely with clear handling instead of crashing", "Validates defensive coding against unexpected user input"));
        }
        if (!details.isEmpty() && tests.size() > 4) {
            return tests.subList(0, 4);
        }
        return tests;
    }
}
