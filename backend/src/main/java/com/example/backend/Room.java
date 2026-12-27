package com.example.backend;

public record Room(String code, String host, String guest, Long problemId,
                   long startsAt, String winner) {
}