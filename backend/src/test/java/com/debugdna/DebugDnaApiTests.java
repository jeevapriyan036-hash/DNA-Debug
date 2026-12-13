package com.debugdna;

import com.debugdna.dto.AnalysisDtos.AnalyzeCodeRequest;
import com.debugdna.dto.AuthDtos.LoginRequest;
import com.debugdna.dto.AuthDtos.RegisterRequest;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class DebugDnaApiTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void healthAndDemoAuthAndAnalysisFlowWork() throws Exception {
        mockMvc.perform(get("/api/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));

        // Register a fresh student
        RegisterRequest register = new RegisterRequest("Maya Lin", "maya@debugdna.dev", "StrongPass@123", "BEGINNER");
        MvcResult regRes = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(register)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andReturn();

        JsonNode regJson = objectMapper.readTree(regRes.getResponse().getContentAsString());
        String token = regJson.get("token").asText();

        // Login with same credentials
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LoginRequest("maya@debugdna.dev", "StrongPass@123"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.user.email").value("maya@debugdna.dev"));

        // Analyze broken Java code (missing semicolon + String ==)
        AnalyzeCodeRequest brokenReq = new AnalyzeCodeRequest(
                "Broken Loop",
                """
                public class Main {
                    public static void main(String[] args) {
                        String s = "hi"
                        if (s == "hi") {
                            System.out.println(s);
                        }
                    }
                }
                """
        );

        MvcResult analyzeRes = mockMvc.perform(post("/api/submissions/analyze")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(brokenReq)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("ERROR"))
                .andExpect(jsonPath("$.diagnostics").isArray())
                .andExpect(jsonPath("$.hints").isArray())
                .andExpect(jsonPath("$.testCases").isArray())
                .andReturn();

        JsonNode analysisNode = objectMapper.readTree(analyzeRes.getResponse().getContentAsString());
        assertThat(analysisNode.get("diagnostics").size()).isGreaterThanOrEqualTo(1);
        assertThat(analysisNode.get("analysisMode").asText()).isEqualTo("RULE_BASED");

        // Verify analytics summary reflects the submission
        mockMvc.perform(get("/api/analytics/summary")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalSubmissions").value(1));
    }
}
