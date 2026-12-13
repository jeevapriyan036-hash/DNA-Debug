package com.debugdna.service;

import org.springframework.stereotype.Service;

import javax.tools.*;
import java.io.ByteArrayOutputStream;
import java.io.OutputStream;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Safely runs Java compiler diagnostics completely in-memory.
 * Submitted code is NEVER executed and NEVER written to disk.
 */
@Service
public class JavaCompilerDiagnosticService {

    private static final Pattern PUBLIC_CLASS_PATTERN =
            Pattern.compile("\\bpublic\\s+(?:final\\s+|abstract\\s+)?(?:class|interface|enum|record)\\s+([A-Za-z_][A-Za-z0-9_]*)");

    public record RawCompilerDiagnostic(
            int lineNumber,
            int columnNumber,
            String severity,
            String code,
            String message
    ) {}

    public List<RawCompilerDiagnostic> compileInMemory(String sourceCode) {
        JavaCompiler compiler = ToolProvider.getSystemJavaCompiler();
        if (compiler == null) {
            return List.of();
        }

        String className = detectClassName(sourceCode);
        DiagnosticCollector<JavaFileObject> diagnostics = new DiagnosticCollector<>();

        try (StandardJavaFileManager stdManager = compiler.getStandardFileManager(diagnostics, Locale.ENGLISH, StandardCharsets.UTF_8);
             InMemoryFileManager fileManager = new InMemoryFileManager(stdManager)) {

            JavaFileObject sourceObj = new InMemoryJavaSource(className, sourceCode);
            JavaCompiler.CompilationTask task = compiler.getTask(
                    null,
                    fileManager,
                    diagnostics,
                    List.of("-Xlint:all", "-proc:none"),
                    null,
                    List.of(sourceObj)
            );
            task.call();
        } catch (Exception ignored) {
            // Static compiler wrapper falls back cleanly to rule-based checks
        }

        List<RawCompilerDiagnostic> result = new ArrayList<>();
        for (Diagnostic<? extends JavaFileObject> d : diagnostics.getDiagnostics()) {
            String severity = switch (d.getKind()) {
                case ERROR -> "ERROR";
                case WARNING, MANDATORY_WARNING -> "WARNING";
                default -> "INFO";
            };
            if ("INFO".equals(severity)) continue;

            int line = d.getLineNumber() > 0 ? (int) d.getLineNumber() : 1;
            int col = d.getColumnNumber() > 0 ? (int) d.getColumnNumber() : 1;
            String code = d.getCode() != null ? d.getCode() : "compiler.diagnostic";
            String msg = d.getMessage(Locale.ENGLISH);
            result.add(new RawCompilerDiagnostic(line, col, severity, code, msg));
        }
        return result;
    }

    private String detectClassName(String sourceCode) {
        Matcher m = PUBLIC_CLASS_PATTERN.matcher(sourceCode);
        if (m.find()) {
            return m.group(1);
        }
        return "Main";
    }

    private static final class InMemoryJavaSource extends SimpleJavaFileObject {
        private final String code;

        InMemoryJavaSource(String className, String code) {
            super(URI.create("string:///" + className + Kind.SOURCE.extension), Kind.SOURCE);
            this.code = code;
        }

        @Override
        public CharSequence getCharContent(boolean ignoreEncodingErrors) {
            return code;
        }
    }

    private static final class InMemoryClassOutput extends SimpleJavaFileObject {
        InMemoryClassOutput(String className, Kind kind) {
            super(URI.create("mem:///" + className.replace('.', '/') + kind.extension), kind);
        }

        @Override
        public OutputStream openOutputStream() {
            return new ByteArrayOutputStream();
        }
    }

    private static final class InMemoryFileManager extends ForwardingJavaFileManager<StandardJavaFileManager> {
        InMemoryFileManager(StandardJavaFileManager fileManager) {
            super(fileManager);
        }

        @Override
        public JavaFileObject getJavaFileForOutput(Location location, String className, JavaFileObject.Kind kind, FileObject sibling) {
            return new InMemoryClassOutput(className, kind);
        }
    }
}
