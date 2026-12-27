package com.example.backend;

import java.io.IOException;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
public class SubmitController {

    private final CodeRunner runner;
    private final TestCaseRepository testCases;

    public SubmitController(CodeRunner runner, TestCaseRepository testCases) {
        this.runner = runner;
        this.testCases = testCases;
    }

    @PostMapping("/api/submit")
    public SubmitResult submit(@RequestBody SubmitRequest request) throws IOException, InterruptedException {
        var tests = request.problemId() == null ? null
                : testCases.findByProblemIdOrderById(request.problemId());
        String code = request.code();
        if (tests == null || tests.isEmpty() || code == null || code.length() > 20_000) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid submission");
        }

        int passed = 0;
        for (TestCase test : tests) {
            RunResult result = runner.run(code, test.input());
            if (result.exitCode() != 0) {
                return new SubmitResult(passed, tests.size(), result.output());
            }
            if (result.output().strip().equals(test.expected())) {
                passed++;
            }
        }
        String message = passed == tests.size() ? "Accepted" : "Wrong answer";
        return new SubmitResult(passed, tests.size(), message);
    }
}