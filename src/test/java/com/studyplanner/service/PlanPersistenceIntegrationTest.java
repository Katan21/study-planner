package com.studyplanner.service;

import com.studyplanner.dto.StudyBlockDto;
import com.studyplanner.model.Exam;
import com.studyplanner.model.StudyBlock;
import com.studyplanner.repository.StudyBlockRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Integration-level test (Sprint 3, Lab 11 — risk: plan correctness with REAL
 * persistence). Unit tests mock the repository; this one uses the real H2 +
 * JPA stack so upsert/status behaviour is verified end to end inside the app.
 * Owner: Ali.
 */
@SpringBootTest
@Transactional
class PlanPersistenceIntegrationTest {

    @Autowired
    private ExamService examService;

    @Autowired
    private PlanService planService;

    @Autowired
    private BlockService blockService;

    @Autowired
    private StudyBlockRepository blockRepository;

    @Test
    void doneStatusSurvivesPlanRegeneration() {
        LocalDate today = LocalDate.now();
        String subject = "Integration Math " + System.nanoTime();

        Exam exam = new Exam();
        exam.setSubject(subject);
        exam.setDate(today.plusDays(2));
        exam.setTime(LocalTime.of(10, 0));
        examService.add(exam);

        List<StudyBlockDto> plan = planService.generatePlan(today);
        StudyBlockDto mine = plan.stream()
                .filter(b -> subject.equals(b.getSubject()))
                .findFirst()
                .orElseThrow(() -> new AssertionError("block for our exam missing from plan"));
        assertNotNull(mine.getId(), "generated plan rows must have an id");

        blockService.markDone(mine.getId());

        // Re-running the generator must NOT reset the done status (upsert).
        planService.generatePlan(today);

        StudyBlock stored = blockRepository.findById(mine.getId())
                .orElseThrow(() -> new AssertionError("block disappeared after regeneration"));
        assertEquals("DONE", stored.getStatus(), "done status must survive plan regeneration");
    }

    @Test
    void postponeDateSurvivesPlanRegeneration() {
        LocalDate today = LocalDate.now();
        LocalDate examDate = today.plusDays(2);
        LocalDate postponedDate = today.plusDays(1);
        String subject = "Integration Postpone " + System.nanoTime();

        Exam exam = new Exam();
        exam.setSubject(subject);
        exam.setDate(examDate);
        exam.setTime(LocalTime.of(11, 0));
        examService.add(exam);

        List<StudyBlockDto> plan = planService.generatePlan(today);
        StudyBlockDto firstBlock = plan.stream()
                .filter(b -> subject.equals(b.getSubject()) && today.equals(b.getDate()))
                .findFirst()
                .orElseThrow(() -> new AssertionError("initial block for our exam missing from plan"));
        assertNotNull(firstBlock.getId(), "generated plan rows must have an id");

        blockService.postpone(firstBlock.getId(), postponedDate, today);

        // Re-running the generator must keep the postponed date and postponedTo marker.
        planService.generatePlan(today);

        StudyBlock stored = blockRepository.findById(firstBlock.getId())
                .orElseThrow(() -> new AssertionError("postponed block disappeared after regeneration"));
        assertEquals(postponedDate, stored.getDate(), "postponed date must persist after plan regeneration");
        assertEquals(postponedDate, stored.getPostponedTo(), "postponedTo must persist after plan regeneration");
    }

    @Test
    void postponePastExamDateThrowsAndKeepsOriginalDate() {
        LocalDate today = LocalDate.now();
        LocalDate examDate = today.plusDays(2);
        String subject = "Integration PastExamDate " + System.nanoTime();

        Exam exam = new Exam();
        exam.setSubject(subject);
        exam.setDate(examDate);
        exam.setTime(LocalTime.of(12, 0));
        examService.add(exam);

        List<StudyBlockDto> plan = planService.generatePlan(today);
        StudyBlockDto firstBlock = plan.stream()
                .filter(b -> subject.equals(b.getSubject()) && today.equals(b.getDate()))
                .findFirst()
                .orElseThrow(() -> new AssertionError("block for our exam missing from plan"));
        assertNotNull(firstBlock.getId());

        LocalDate originalDate = firstBlock.getDate();

        assertThrows(
                IllegalArgumentException.class,
                () -> blockService.postpone(firstBlock.getId(), examDate.plusDays(1), today),
                "postponing past examDate must throw IllegalArgumentException"
        );

        StudyBlock stored = blockRepository.findById(firstBlock.getId())
                .orElseThrow(() -> new AssertionError("block missing from repository after failed postpone"));
        assertEquals(originalDate, stored.getDate(), "stored block must keep its original date");
        assertNull(stored.getPostponedTo(), "postponedTo must remain null when postpone fails");
    }
}
