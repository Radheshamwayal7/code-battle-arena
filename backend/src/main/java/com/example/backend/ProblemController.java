package com.example.backend;

import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/problems")
public class ProblemController {

    @GetMapping
    public List<Problem> getAll() {
        return List.of(
                new Problem(1L, "Sum of Two Numbers", "Read two integers and print their sum.", "Easy"),
                new Problem(2L, "Reverse a String", "Read a word and print it reversed.", "Easy")
        );
    }
}