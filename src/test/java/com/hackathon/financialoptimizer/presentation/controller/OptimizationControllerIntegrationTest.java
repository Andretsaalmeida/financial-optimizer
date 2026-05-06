package com.hackathon.financialoptimizer.presentation.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.hackathon.financialoptimizer.infrastructure.ai.SpringAiService;
import com.hackathon.financialoptimizer.presentation.dto.request.FinancialProfileRequest;
import com.hackathon.financialoptimizer.presentation.dto.request.InvestmentRequest;
import com.hackathon.financialoptimizer.presentation.dto.request.LoginRequest;
import com.hackathon.financialoptimizer.presentation.dto.request.OptimizationRequest;
import com.hackathon.financialoptimizer.presentation.dto.request.RegisterRequest;
import com.hackathon.financialoptimizer.presentation.dto.request.TransactionRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("dev")
class OptimizationControllerIntegrationTest {

    @Autowired MockMvc mockMvc;
    @Autowired ObjectMapper objectMapper;
    @MockBean SpringAiService springAiService; // evita conexão real com OpenAI

    private String jwtToken;

    @BeforeEach
    void setUp() throws Exception {
        String uniqueEmail = "opttest+" + System.nanoTime() + "@test.com";
        var register = new RegisterRequest(uniqueEmail, "password123", "Opt User");

        mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(register)));

        MvcResult loginResult = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LoginRequest(uniqueEmail, "password123"))))
                .andReturn();

        var json = objectMapper.readTree(loginResult.getResponse().getContentAsString());
        jwtToken = json.get("token").asText();

        // create profile
        var profile = new FinancialProfileRequest(
                new BigDecimal("8000"), new BigDecimal("3000"),
                new BigDecimal("1000"), "MEDIUM");
        mockMvc.perform(post("/api/profile")
                .contentType(MediaType.APPLICATION_JSON)
                .header("Authorization", "Bearer " + jwtToken)
                .content(objectMapper.writeValueAsString(profile)));

        // add an investment
        var investment = new InvestmentRequest(
                "Tesouro Direto", "Renda fixa segura",
                new BigDecimal("500"), new BigDecimal("12.5"),
                "LOW", 8, "FIXED_INCOME");
        mockMvc.perform(post("/api/investments")
                .contentType(MediaType.APPLICATION_JSON)
                .header("Authorization", "Bearer " + jwtToken)
                .content(objectMapper.writeValueAsString(investment)));

        // add a non-essential transaction
        var tx = new TransactionRequest(
                "Netflix", new BigDecimal("50"), "ENTERTAINMENT",
                "EXPENSE", LocalDate.of(2026, 5, 1), false, new BigDecimal("100"), 3);
        mockMvc.perform(post("/api/transactions")
                .contentType(MediaType.APPLICATION_JSON)
                .header("Authorization", "Bearer " + jwtToken)
                .content(objectMapper.writeValueAsString(tx)));
    }

    @Test
    void shouldRunOptimizationSuccessfully() throws Exception {
        var request = new OptimizationRequest("MAXIMIZE_ROI", new BigDecimal("1000"));

        mockMvc.perform(post("/api/optimization/run")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", "Bearer " + jwtToken)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNotEmpty())
                .andExpect(jsonPath("$.strategyType").value("MAXIMIZE_ROI"))
                .andExpect(jsonPath("$.selectedItems").isArray());
    }

    @Test
    void shouldListOptimizationResults() throws Exception {
        var request = new OptimizationRequest("BALANCED", new BigDecimal("2000"));
        mockMvc.perform(post("/api/optimization/run")
                .contentType(MediaType.APPLICATION_JSON)
                .header("Authorization", "Bearer " + jwtToken)
                .content(objectMapper.writeValueAsString(request)));

        mockMvc.perform(get("/api/optimization/results")
                        .header("Authorization", "Bearer " + jwtToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());
    }

    @Test
    void shouldReturn401WithoutToken() throws Exception {
        var request = new OptimizationRequest("MAXIMIZE_ROI", new BigDecimal("1000"));

        mockMvc.perform(post("/api/optimization/run")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isUnauthorized());
    }
}
