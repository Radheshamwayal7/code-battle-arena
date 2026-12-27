package com.example.backend;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.http.HttpStatus;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/rooms")
public class RoomController {

    private final Map<String, Room> rooms = new ConcurrentHashMap<>();
    private final SimpMessagingTemplate messaging;

    public RoomController(SimpMessagingTemplate messaging) {
        this.messaging = messaging;
    }

    @PostMapping
    public Room create(@RequestBody PlayerRequest request) {
        String name = check(request.name());
        Room room;
        do {
            String code = UUID.randomUUID().toString().substring(0, 6).toUpperCase();
            room = new Room(code, name, null, 1L, 0);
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
            long startsAt = System.currentTimeMillis() + 4000;
            return new Room(key, room.host(), name, room.problemId(), startsAt);
        });
        Room result = found(joined);
        messaging.convertAndSend("/topic/rooms/" + result.code(), result);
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