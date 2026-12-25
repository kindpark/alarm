package com.msa.alarm.dto;

import com.msa.alarm.entity.Notification;
import lombok.Builder;

import java.time.Instant;

// 알림 한 개 응답 (API_SPEC §13.2). 목록 API 와 SSE 가 같은 모양을 쓴다.
// { "id", "type", "actorId", "postId", "createdAt", "read" }
// 문구("OO님이 답글을 남겼습니다")는 넣지 않는다. 닉네임은 바뀔 수 있으므로 프론트가 type 과 actorId 로 그때그때 만든다.
@Builder
public record NotificationResponseDto(
        Long id,
        String type,
        Long actorId,
        // 팔로우 알림은 글이 없으므로 null
        Long postId,
        // Instant 는 "2026-11-17T09:30:00Z" 처럼 UTC 로 나간다 (스펙 형식과 같음)
        Instant createdAt,
        // 스펙의 JSON 키는 "read". record 는 필드 이름이 그대로 JSON 키가 되므로 isRead 로 바꾸면 키도 바뀐다
        boolean read
) {
    public static NotificationResponseDto from(Notification entity) {
        return NotificationResponseDto.builder()
                .id(entity.getId())
                .type(entity.getType())
                .actorId(entity.getActorId())
                .postId(entity.getPostId())
                .createdAt(entity.getCreatedAt())
                .read(entity.isRead())
                .build();
    }
}
