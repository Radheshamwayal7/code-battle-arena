package com.example.backend;

import java.util.List;
import org.springframework.data.domain.Sort;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/problems")
public class ProblemController {

    private final ProblemRepository repository;

    public ProblemController(ProblemRepository repository) {
        this.repository = repository;
        if (repository.count() == 0) {
            repository.saveAll(List.of(
                    new Problem(1L, "Sum of Two Numbers", "Read two integers and print their sum.", "Easy"),
                    new Problem(2L, "Reverse a String", "Read a word and print it reversed.", "Easy")
            ));
        }
    }

    @GetMapping
    public List<Problem> getAll() {
        return repository.findAll(Sort.by("id"));
    }
}