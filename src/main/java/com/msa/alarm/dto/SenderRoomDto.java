package com.msa.alarm.dto;


public record SenderRoomDto(
        Long actorId,
        Long roomId,
        String content
) {
    public static SenderRoomDto of(Long actorId, Long roomId, String content) {

        return new SenderRoomDto(actorId,  roomId, content);
    }
}
