package com.example.backend;

import java.util.List;
import org.springframework.data.domain.PageRequest;
import org.springframework.web.bind.annotation.*;

@RestController
public class LeaderboardController {

    private final MatchRecordRepository matches;

    public LeaderboardController(MatchRecordRepository matches) {
        this.matches = matches;
    }

    @GetMapping("/api/leaderboard")
    public List<MatchRecordRepository.Score> top() {
        return matches.top(PageRequest.of(0, 10));
    }
}