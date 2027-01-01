package com.example.backend;

import java.io.IOException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import org.springframework.http.HttpStatus;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/rooms")
public class RoomController {

    private static final long MATCH_MS = 10 * 60 * 1000L;
    private static final SecureRandom RANDOM = new SecureRandom();

    private record SeatTokens(String host, String guest) {}

    private final Map<String, Room> rooms = new ConcurrentHashMap<>();
    private final Map<String, SeatTokens> seatTokens = new ConcurrentHashMap<>();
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
    public RoomResponse create(@RequestBody PlayerRequest request) {
        String name = check(request.name());
        var all = problems.findAll();
        if (all.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "No coding problems are available yet");
        }

        Long problemId = all.get(ThreadLocalRandom.current().nextInt(all.size())).getId();
        Room room;
        do {
            byte[] bytes = new byte[5];
            RANDOM.nextBytes(bytes);
            String code = Base64.getUrlEncoder().withoutPadding()
                    .encodeToString(bytes).substring(0, 6).toUpperCase();
            room = new Room(code, name, null, problemId, 0, null);
        } while (rooms.putIfAbsent(room.code(), room) != null);

        String token = newToken();
        seatTokens.put(room.code(), new SeatTokens(token, null));
        return RoomResponse.forPlayer(room, name, token);
    }

    @PostMapping("/{code}/join")
    public RoomResponse join(@PathVariable String code, @RequestBody PlayerRequest request) {
        String name = check(request.name());
        String roomCode = code.toUpperCase();
        AtomicReference<String> guestToken = new AtomicReference<>();
        Room joined = rooms.computeIfPresent(roomCode, (key, room) -> {
            if (room.guest() != null) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Room is full");
            }
            if (room.host().equalsIgnoreCase(name)) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Choose a different name");
            }
            String token = newToken();
            SeatTokens existing = seatTokens.get(key);
            if (existing == null) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Room is no longer available");
            }
            seatTokens.put(key, new SeatTokens(existing.host(), token));
            guestToken.set(token);
            return new Room(key, room.host(), name, room.problemId(),
                    System.currentTimeMillis() + 4000, null);
        });

        Room result = found(joined);
        messaging.convertAndSend(topic(result.code()), result);
        return RoomResponse.forPlayer(result, name, guestToken.get());
    }

    @PostMapping("/{code}/submit")
    public SubmitResult submit(@PathVariable String code, @RequestBody MatchSubmitRequest request)
            throws IOException, InterruptedException {
        Room room = get(code);
        String player = authenticatedPlayer(room, request.playerToken());
        long now = System.currentTimeMillis();
        if (room.guest() == null || room.winner() != null
                || now < room.startsAt() || now > room.startsAt() + MATCH_MS) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This match is not accepting submissions");
        }

        SubmitResult result = judge.submit(new SubmitRequest(room.problemId(), request.code()));
        String roomTopic = topic(room.code());
        messaging.convertAndSend(roomTopic + "/progress",
                new Progress(player, result.passed(), result.total()));

        AtomicBoolean changed = new AtomicBoolean(false);
        AtomicReference<Room> finalRoom = new AtomicReference<>();
        long completedAt = System.currentTimeMillis();
        rooms.computeIfPresent(room.code(), (key, current) -> {
            if (current.winner() != null) {
                finalRoom.set(current);
                return current;
            }

            Room next = current;
            if (completedAt >= current.startsAt() + MATCH_MS) {
                next = withWinner(current, "DRAW");
            } else if (result.total() > 0 && result.passed() == result.total()) {
                next = withWinner(current, player);
            }

            if (next != current) changed.set(true);
            finalRoom.set(next);
            return next;
        });

        if (changed.get()) {
            Room finished = finalRoom.get();
            messaging.convertAndSend(roomTopic, finished);
            matches.save(new MatchRecord(finished));
        }
        return result;
    }

    @GetMapping("/{code}")
    public Room get(@PathVariable String code) {
        return found(rooms.get(code.toUpperCase()));
    }

    /**
     * The server, not an individual browser, owns the match deadline.
     * A timed-out match is recorded as a draw and broadcast to both players.
     */
    @Scheduled(fixedDelay = 1000)
    public void finishExpiredMatches() {
        long now = System.currentTimeMillis();
        for (String code : rooms.keySet()) {
            AtomicBoolean changed = new AtomicBoolean(false);
            AtomicReference<Room> finished = new AtomicReference<>();
            rooms.computeIfPresent(code, (key, room) -> {
                if (room.guest() == null || room.winner() != null || room.startsAt() == 0
                        || now < room.startsAt() + MATCH_MS) {
                    return room;
                }
                Room draw = withWinner(room, "DRAW");
                changed.set(true);
                finished.set(draw);
                return draw;
            });
            if (changed.get()) {
                messaging.convertAndSend(topic(code), finished.get());
                matches.save(new MatchRecord(finished.get()));
            }
        }
    }

    private String authenticatedPlayer(Room room, String suppliedToken) {
        SeatTokens tokens = seatTokens.get(room.code());
        if (tokens == null || suppliedToken == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid player session");
        }
        if (matchesToken(suppliedToken, tokens.host())) return room.host();
        if (tokens.guest() != null && matchesToken(suppliedToken, tokens.guest())) return room.guest();
        throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid player session");
    }

    private boolean matchesToken(String supplied, String expected) {
        return expected != null && MessageDigest.isEqual(
                supplied.getBytes(java.nio.charset.StandardCharsets.UTF_8),
                expected.getBytes(java.nio.charset.StandardCharsets.UTF_8));
    }

    private String newToken() {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private Room withWinner(Room room, String winner) {
        return new Room(room.code(), room.host(), room.guest(),
                room.problemId(), room.startsAt(), winner);
    }

    private String topic(String code) {
        return "/topic/rooms/" + code;
    }

    private Room found(Room room) {
        if (room == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Room not found");
        }
        return room;
    }

    private String check(String name) {
        if (name == null || name.isBlank() || name.strip().length() > 20) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Enter a name up to 20 characters");
        }
        return name.strip();
    }
}
