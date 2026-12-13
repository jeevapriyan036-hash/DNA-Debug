package com.debugdna.config;

import com.debugdna.dto.AnalysisDtos.AnalyzeCodeRequest;
import com.debugdna.entity.User;
import com.debugdna.repository.CodeSubmissionRepository;
import com.debugdna.repository.UserRepository;
import com.debugdna.service.AnalysisService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
public class DataSeeder implements CommandLineRunner {

    private final UserRepository userRepository;
    private final CodeSubmissionRepository submissionRepository;
    private final PasswordEncoder passwordEncoder;
    private final AnalysisService analysisService;
    private final String demoPassword;

    public DataSeeder(
            UserRepository userRepository,
            CodeSubmissionRepository submissionRepository,
            PasswordEncoder passwordEncoder,
            AnalysisService analysisService,
            @Value("${app.demo.password}") String demoPassword) {
        this.userRepository = userRepository;
        this.submissionRepository = submissionRepository;
        this.passwordEncoder = passwordEncoder;
        this.analysisService = analysisService;
        this.demoPassword = demoPassword;
    }

    @Override
    public void run(String... args) {
        User demo = userRepository.findByEmailIgnoreCase("demo@debugdna.dev").orElseGet(() -> {
            User u = new User();
            u.setName("Aarav Sharma");
            u.setEmail("demo@debugdna.dev");
            u.setPasswordHash(passwordEncoder.encode(demoPassword));
            u.setSkillLevel("BEGINNER");
            u.setPreferredTopic("Loops, Arrays & String Equality");
            return userRepository.save(u);
        });

        if (!submissionRepository.findByUserIdOrderByCreatedAtDesc(demo.getId()).isEmpty()) {
            return;
        }

        analysisService.analyzeAndSave(demo, new AnalyzeCodeRequest(
                "Missing Semicolon in Greeting",
                """
                public class Main {
                    public static void main(String[] args) {
                        String message = "Welcome to DebugDNA"
                        System.out.println(message);
                    }
                }
                """
        ));

        analysisService.analyzeAndSave(demo, new AnalyzeCodeRequest(
                "String Comparison Bug",
                """
                public class Main {
                    public static void main(String[] args) {
                        String role = new String("admin");
                        if (role == "admin") {
                            System.out.println("Access granted");
                        }
                    }
                }
                """
        ));

        analysisService.analyzeAndSave(demo, new AnalyzeCodeRequest(
                "Array Loop Off-By-One",
                """
                public class Main {
                    public static void main(String[] args) {
                        int[] scores = {85, 92, 78, 95};
                        int sum = 0;
                        for (int i = 0; i <= scores.length; i++) {
                            sum += scores[i];
                        }
                        System.out.println(sum);
                    }
                }
                """
        ));

        analysisService.analyzeAndSave(demo, new AnalyzeCodeRequest(
                "Missing Return in Grade Helper",
                """
                public class Main {
                    public static String getGrade(int score) {
                        if (score >= 90) {
                            return "A";
                        } else if (score >= 75) {
                            return "B";
                        }
                    }
                    public static void main(String[] args) {
                        System.out.println(getGrade(82));
                    }
                }
                """
        ));

        analysisService.analyzeAndSave(demo, new AnalyzeCodeRequest(
                "Safe Array Sum Refactor",
                """
                public class Main {
                    public static int sumScores(int[] scores) {
                        if (scores == null) return 0;
                        int total = 0;
                        for (int score : scores) {
                            total += score;
                        }
                        return total;
                    }
                    public static void main(String[] args) {
                        int[] scores = {85, 92, 78, 95};
                        System.out.println("Total: " + sumScores(scores));
                    }
                }
                """
        ));
    }
}
