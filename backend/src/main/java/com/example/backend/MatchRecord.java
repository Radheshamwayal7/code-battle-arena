package com.example.backend;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
public class MatchRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String host;
    private String guest;
    private String winner;
    private Long problemId;
    private Instant finishedAt;

    protected MatchRecord() {
    }

    public MatchRecord(Room room) {
        this.host = room.host();
        this.guest = room.guest();
        this.winner = room.winner();
        this.problemId = room.problemId();
        this.finishedAt = Instant.now();
    }
}