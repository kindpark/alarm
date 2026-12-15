package com.msa.alarm.dto;


public record SenderRoomDto(
        Long actorId,
        Long roomId
) {
    public static SenderRoomDto of(Long actorId, Long roomId) {
        return new SenderRoomDto(actorId,  roomId);
    }
}
