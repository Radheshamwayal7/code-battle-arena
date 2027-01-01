package com.example.backend;

/**
 * A room snapshot with the private seat credential for the player receiving it.
 * Seat credentials are never included in room WebSocket broadcasts.
 */
public record RoomResponse(
        String code,
        String host,
        String guest,
        Long problemId,
        long startsAt,
        String winner,
        String player,
        String playerToken
) {
    public static RoomResponse forPlayer(Room room, String player, String token) {
        return new RoomResponse(room.code(), room.host(), room.guest(),
                room.problemId(), room.startsAt(), room.winner(), player, token);
    }
}
