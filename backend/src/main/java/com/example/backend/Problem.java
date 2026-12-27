package com.example.backend;

import jakarta.persistence.*;

@Entity
public class Problem {

    @Id
    private Long id;
    private String title;
    @Column(length = 1000)
    private String description;
    private String difficulty;

    protected Problem() {
    }

    public Problem(Long id, String title, String description, String difficulty) {
        this.id = id;
        this.title = title;
        this.description = description;
        this.difficulty = difficulty;
    }

    public Long getId() { return id; }
    public String getTitle() { return title; }
    public String getDescription() { return description; }
    public String getDifficulty() { return difficulty; }
}