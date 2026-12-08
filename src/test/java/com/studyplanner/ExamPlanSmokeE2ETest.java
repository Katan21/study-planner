package com.studyplanner;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * End-to-end smoke test (Sprint 3, Lab 11 — critical user journey through the
 * HTTP interface: create exam -> plan -> mark done -> plan shows done).
 * Uses MockMvc + JsonNode so no extra test dependencies are needed.
 * Owner: Bayastan.
 */
@SpringBootTest
@AutoConfigureMockMvc
class ExamPlanSmokeE2ETest {

    @Autowired
    private MockMvc mockMvc;

    // Built manually (Boot 4 exposes no ObjectMapper bean in the mock servlet
    // context by default); we only read string/number fields, no date binding.
    private final ObjectMapper objectMapper = new ObjectMapper();

    @BeforeEach
    void clearExams() throws Exception {
        MvcResult result = mockMvc.perform(get("/api/exams"))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode exams = objectMapper.readTree(result.getResponse().getContentAsString());
        for (JsonNode e : exams) {
            mockMvc.perform(delete("/api/exams/" + e.get("id").asLong()))
                    .andExpect(status().is2xxSuccessful());
        }
    }

    @Test
    void createExam_plan_markDone_endToEnd() throws Exception {
        LocalDate today = LocalDate.now();
        String subject = "E2E Physics " + System.nanoTime();

        Map<String, Object> exam = new HashMap<>();
        exam.put("subject", subject);
        exam.put("date", today.plusDays(2).toString());
        exam.put("time", "09:00");

        mockMvc.perform(post("/api/exams")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(exam)))
                .andExpect(status().is2xxSuccessful());

        JsonNode mine = findBlock(getPlan(today), subject);
        assertNotNull(mine, "plan should contain a block for the new exam");
        assertTrue(mine.get("id").canConvertToLong(), "plan row must have an id");

        mockMvc.perform(post("/api/blocks/" + mine.get("id").asLong() + "/done"))
                .andExpect(status().is2xxSuccessful());

        JsonNode doneBlock = findBlock(getPlan(today), subject);
        assertEquals("DONE", doneBlock.get("status").asText(), "plan must show the block as DONE");
    }

    @Test
    void postponeBlock_validDate_updatesPlan() throws Exception {
        LocalDate today = LocalDate.now();
        LocalDate examDate = today.plusDays(2);
        LocalDate postponedDate = today.plusDays(1);
        String subject = "E2E Postpone " + System.nanoTime();

        Map<String, Object> exam = new HashMap<>();
        exam.put("subject", subject);
        exam.put("date", examDate.toString());
        exam.put("time", "10:00");

        mockMvc.perform(post("/api/exams")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(exam)))
                .andExpect(status().is2xxSuccessful());

        JsonNode mine = findBlock(getPlan(today), subject);
        assertNotNull(mine, "plan should contain a block for the new exam");
        long blockId = mine.get("id").asLong();

        mockMvc.perform(post("/api/blocks/" + blockId + "/postpone")
                        .param("newDate", postponedDate.toString()))
                .andExpect(status().is2xxSuccessful());

        JsonNode updatedBlock = findBlock(getPlan(today), subject);
        assertNotNull(updatedBlock, "postponed block must still appear in plan");
        assertEquals(postponedDate.toString(), updatedBlock.get("date").asText(),
                "plan row must show the updated postponed date");
        assertEquals(postponedDate.toString(), updatedBlock.path("postponedTo").asText(),
                "plan row must expose postponedTo");
    }

    @Test
    void postponeBlock_pastExamDate_returns400AndKeepsDate() throws Exception {
        LocalDate today = LocalDate.now();
        LocalDate examDate = today.plusDays(2);
        String subject = "E2E InvalidPostpone " + System.nanoTime();

        Map<String, Object> exam = new HashMap<>();
        exam.put("subject", subject);
        exam.put("date", examDate.toString());
        exam.put("time", "11:00");

        mockMvc.perform(post("/api/exams")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(exam)))
                .andExpect(status().is2xxSuccessful());

        JsonNode mine = findBlock(getPlan(today), subject);
        assertNotNull(mine, "plan should contain a block for the new exam");
        long blockId = mine.get("id").asLong();
        String originalDate = mine.get("date").asText();

        mockMvc.perform(post("/api/blocks/" + blockId + "/postpone")
                        .param("newDate", examDate.plusDays(1).toString()))
                .andExpect(status().isBadRequest());

        JsonNode unchangedBlock = findBlock(getPlan(today), subject);
        assertNotNull(unchangedBlock, "block must remain in plan after rejected postpone");
        assertEquals(originalDate, unchangedBlock.get("date").asText(),
                "plan row must keep its original date when postpone fails");
    }

    private JsonNode getPlan(LocalDate startDate) throws Exception {
        MvcResult result = mockMvc.perform(get("/api/plan").param("startDate", startDate.toString()))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString());
    }

    private JsonNode findBlock(JsonNode blocks, String subject) {
        for (JsonNode b : blocks) {
            if (subject.equals(b.path("subject").asText())) {
                return b;
            }
        }
        return null;
    }
}