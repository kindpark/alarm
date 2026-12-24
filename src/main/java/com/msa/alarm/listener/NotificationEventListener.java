package com.msa.alarm.listener;

import com.msa.alarm.service.NotificationService;
import com.msa.alarm.global.event.EventMessage;
import com.msa.alarm.dto.NotificationResponseDto;
import com.msa.alarm.dto.SenderRoomDto;
import com.msa.alarm.entity.Notification;
import com.msa.alarm.repository.NotificationRepository;
import com.msa.alarm.sse.SseHub;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Objects;

@Slf4j
@Component
@RequiredArgsConstructor
public class NotificationEventListener {

    private final NotificationRepository notificationRepository;
    private final NotificationService notificationService;
    private final SseHub hub;

    @RabbitListener(queues = "${rabbitmq.queue.name}") // 실제 큐 이름 또는 프로퍼티 지정 필요
    public void handleEvent(EventMessage evt) {
        if(evt.getType().equals("dm.created")){
            hub.sendToUser(evt.getRecipientId(), "dm", SenderRoomDto.of(evt.getActorId(), evt.getRoomId(), evt.getContent()));
            return;
        }
        if(evt.getType().equals("user.deleted")){
            notificationService.deletedUsersAlarm(evt.getActorId());
            return;
        }
        if(evt.getType().equals("user.token.revoked")){
            hub.revokeEmitter(evt.getActorId());
            return;
        }
        if (!NotificationService.NOTIFIABLE_TYPES.contains(
                evt.getType())
                || evt.getRecipientId() == null) {
            return;
        }
        if(Objects.equals(evt.getActorId(), evt.getRecipientId())){
            return;
        }
        if (evt.getEventId() == null || evt.getEventId().isBlank()) {
            throw new IllegalArgumentException("eventId가 없는 이벤트");
        }

        Long recipientId = evt.getRecipientId();
        Instant createdAt = (evt.getOccurredAt() != null ?
                evt.getOccurredAt() : Instant.now());

        Notification saved;
        try {
            saved = notificationRepository.saveAndFlush(
                    new Notification(recipientId, evt.getType(), evt.getActorId(), evt.getPostId(), evt.getEventId(), createdAt)
            );
        } catch (DataIntegrityViolationException e) {
            log.info("중복 이벤트 무시 eventId={}", evt.getEventId());
            return; // 중복 시 아래 SSE 발송을 타지 않도록 반드시 return
        }

        Integer delivered = hub.sendToUser(recipientId, "notification", NotificationResponseDto.from(saved));
        log.info("알림 생성 id={} type={} recipient={} sse={}", saved.getId(), saved.getType(), recipientId, delivered);
    }
}
