package com.example.backend;

import java.io.IOException;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
public class RunController {

    private final CodeRunner runner;

    public RunController(CodeRunner runner) {
        this.runner = runner;
    }

    @PostMapping("/api/run")
    public RunResult run(@RequestBody RunRequest request) throws IOException, InterruptedException {
        String code = request.code();
        String input = request.input() == null ? "" : request.input();
        if (code == null || code.length() > 20_000 || input.length() > 1_000) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Missing or too large");
        }
        return runner.run(code, input);
    }
}