package com.example.backend;

import java.io.IOException;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.atomic.AtomicBoolean;
import org.springframework.http.HttpStatus;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/rooms")
public class RoomController {

    private static final long MATCH_MS = 10 * 60 * 1000;

    private final Map<String, Room> rooms = new ConcurrentHashMap<>();
    private final SimpMessagingTemplate messaging;
    private final SubmitController judge;
    private final ProblemRepository problems;
    private final MatchRecordRepository matches;

    public RoomController(SimpMessagingTemplate messaging, SubmitController judge,
                          ProblemRepository problems, MatchRecordRepository matches) {
        this.messaging = messaging;
        this.judge = judge;
        this.problems = problems;
        this.matches = matches;
    }

    @PostMapping
    public Room create(@RequestBody PlayerRequest request) {
        String name = check(request.name());
        var all = problems.findAll();
        Long problemId = all.get(ThreadLocalRandom.current().nextInt(all.size())).getId();
        Room room;
        do {
            String code = UUID.randomUUID().toString().substring(0, 6).toUpperCase();
            room = new Room(code, name, null, problemId, 0, null);
        } while (rooms.putIfAbsent(room.code(), room) != null);
        return room;
    }

    @PostMapping("/{code}/join")
    public Room join(@PathVariable String code, @RequestBody PlayerRequest request) {
        String name = check(request.name());
        Room joined = rooms.computeIfPresent(code.toUpperCase(), (key, room) -> {
            if (room.guest() != null) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Room is full");
            }
            if (room.host().equalsIgnoreCase(name)) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Name already taken");
            }
            long startsAt = System.currentTimeMillis() + 4000;
            return new Room(key, room.host(), name, room.problemId(), startsAt, null);
        });
        Room result = found(joined);
        messaging.convertAndSend("/topic/rooms/" + result.code(), result);
        return result;
    }

    @PostMapping("/{code}/submit")
    public SubmitResult submit(@PathVariable String code, @RequestBody MatchSubmitRequest request)
            throws IOException, InterruptedException {
        Room room = get(code);
        String player = request.player();
        long now = System.currentTimeMillis();
        boolean isPlayer = player != null
                && (player.equals(room.host()) || player.equals(room.guest()));
        if (!isPlayer || room.guest() == null || room.winner() != null
                || now < room.startsAt() || now > room.startsAt() + MATCH_MS) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Submission not allowed");
        }

        SubmitResult result = judge.submit(new SubmitRequest(room.problemId(), request.code()));
        String topic = "/topic/rooms/" + room.code();
        messaging.convertAndSend(topic + "/progress",
                new Progress(player, result.passed(), result.total()));

        if (result.passed() == result.total()) {
            var firstWin = new AtomicBoolean();
            Room finished = rooms.computeIfPresent(room.code(), (key, r) -> {
                if (r.winner() != null) return r;
                firstWin.set(true);
                return new Room(key, r.host(), r.guest(), r.problemId(), r.startsAt(), player);
            });
            messaging.convertAndSend(topic, finished);
            if (firstWin.get()) matches.save(new MatchRecord(finished));
        }
        return result;
    }

    @GetMapping("/{code}")
    public Room get(@PathVariable String code) {
        return found(rooms.get(code.toUpperCase()));
    }

    private Room found(Room room) {
        if (room == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Room not found");
        }
        return room;
    }

    private String check(String name) {
        if (name == null || name.isBlank() || name.length() > 20) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Enter a name up to 20 characters");
        }
        return name.strip();
    }
}