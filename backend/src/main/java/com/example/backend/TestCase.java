package com.example.backend;

import jakarta.persistence.*;

@Entity
public class TestCase {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long problemId;
    @Column(name = "input_data", length = 1000)
    private String input;
    @Column(name = "expected_output", length = 1000)
    private String expected;

    protected TestCase() {
    }

    public String input() { return input; }
    public String expected() { return expected; }
}