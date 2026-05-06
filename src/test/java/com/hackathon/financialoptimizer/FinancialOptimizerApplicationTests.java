package com.hackathon.financialoptimizer;

import com.hackathon.financialoptimizer.infrastructure.ai.SpringAiService;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest
@ActiveProfiles("dev")
class FinancialOptimizerApplicationTests {

    @MockBean
    SpringAiService springAiService;

    @Test
    void contextLoads() {
    }
}
