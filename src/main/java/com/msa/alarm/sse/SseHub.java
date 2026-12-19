package com.msa.alarm.sse;

import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
@Slf4j
@Component
public class SseHub {
    private final Map<Long, CopyOnWriteArrayList<SseEmitter>> emitters
            = new ConcurrentHashMap<>();
    public SseEmitter subscribe(Long userId){
        SseEmitter emitter = new SseEmitter(60 * 1000L * 30);
        // 목록 만들기와 추가를 한 번에(compute) 한다. removeEmitter 가 빈 목록의 키를 지우므로,
        // computeIfAbsent(...).add() 로 나눠 하면 그 사이에 키가 지워져 emitter 가 맵 밖 목록에 들어갈 수 있다.
        emitters.compute(userId, (k, list) -> {
            CopyOnWriteArrayList<SseEmitter> l = (list != null) ? list : new CopyOnWriteArrayList<>();
            l.add(emitter);
            return l;
        });

        // 연결 종료시 자원 정리
        emitter.onCompletion(() -> removeEmitter(userId, emitter));
        emitter.onTimeout(() -> removeEmitter(userId, emitter));
        emitter.onError((e) -> removeEmitter(userId, emitter));

        // 연결 직후 주석(comment) 이벤트 전송 (초기 연결 확인 및 503 에러 방지)
        try {
            emitter.send(SseEmitter.event()
                    .comment("connected"));

        } catch (IOException e) {
            removeEmitter(userId, emitter);
        }
        return emitter;
    }
    // 유저에게 정보 전송
    public Integer sendToUser(Long userId, String eventName, Object dto){
        List<SseEmitter> userEmitters = emitters.get(userId);
        if(userEmitters == null || userEmitters.isEmpty()){
            return 0;
        }
        Integer deliverCount = 0;
        for(SseEmitter emitter : userEmitters){
            if(sendToClient(emitter, userId, eventName, dto)){
                deliverCount++;
            }
        }
        return deliverCount;
    }
    // 15초 마다 살아있음을 알리는 스케쥴 메서드. 알아서 부르니 어딘가에 넣을 이유 X
    @Scheduled(fixedDelay = 15000)
    public void ping(){
        String pings = "ping";
        emitters.forEach((userId, emitters) -> {
            new ArrayList<>(emitters).forEach(userEmitters -> {
                sendToClient(userEmitters, userId, pings, pings);
            });
        });
    }
    // 왜 private?
    // 허브 내에서만 쓰이는 도우미 메서드이므로 타 클래스가 알 필요 없음
    private Boolean sendToClient(SseEmitter emitter, Long userId, String name, Object data){
        try{
            emitter.send(SseEmitter.event().name(name).data(data));
            return true;
        }catch(Exception e){
            emitter.complete();
            // 완료처리하고 즉시 제거
            removeEmitter(userId, emitter);
        }
        return false;
    }

    // emitter 삭제
    // 목록이 비면 키까지 지운다 (null 을 돌려주면 ConcurrentHashMap 이 그 키를 제거). 키 단위로 원자적이다
    private void removeEmitter(Long userId, SseEmitter emitter){
        emitters.computeIfPresent(userId, (k, list) -> {
            list.remove(emitter);
            return list.isEmpty() ? null : list;
        });
    }

    // emitter 끊고 삭제
    public void revokeEmitter(Long userId){
        List<SseEmitter> userEmitters = emitters.remove(userId);
        if(userEmitters == null || userEmitters.isEmpty()){
            return;
        }
        userEmitters.forEach(emitter -> {
            try{
                emitter.complete();
            }catch(Exception e){
                // 무시
                log.debug("회원 정보 변경자의 emitter를 폐기했지만, 에러 발생 userId {}",userId, e);
            }
        });
    }
}
