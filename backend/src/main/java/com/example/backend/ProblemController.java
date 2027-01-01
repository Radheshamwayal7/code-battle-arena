package com.example.backend;

import java.util.List;
import org.springframework.data.domain.Sort;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/problems")
public class ProblemController {

    private final ProblemRepository repository;
    private final TestCaseRepository testCases;

    public ProblemController(ProblemRepository repository, TestCaseRepository testCases) {
        this.repository = repository;
        this.testCases = testCases;

        if (repository.count() == 0) {
            repository.saveAll(List.of(
                    new Problem(1L, "Sum of Two Numbers",
                            "Read two integers and print their sum.", "Easy"),
                    new Problem(2L, "Reverse a String",
                            "Read a word and print it reversed.", "Easy")
            ));
        }

        seedTestCases(1L, List.of(
                new TestCase(1L, "2 3", "5"),
                new TestCase(1L, "-4 9", "5"),
                new TestCase(1L, "0 0", "0")
        ));
        seedTestCases(2L, List.of(
                new TestCase(2L, "hello", "olleh"),
                new TestCase(2L, "CodeBattle", "elttaB edoC"),
                new TestCase(2L, "a", "a")
        ));
    }

    private void seedTestCases(Long problemId, List<TestCase> defaults) {
        if (testCases.findByProblemIdOrderById(problemId).isEmpty()) {
            testCases.saveAll(defaults);
        }
    }

    @GetMapping
    public List<Problem> getAll() {
        return repository.findAll(Sort.by("id"));
    }
}
