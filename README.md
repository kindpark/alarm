# 알림 서비스 (alarm)

> **MSA 기반 SNS · 피드 시스템**의 알림 서비스입니다.
> 전체 구조, 설계, 장애 실험, 실행 방법은 중심 저장소 **[msa_post_feed](https://github.com/kindpark/msa_post_feed)** 에 정리되어 있습니다.

## 하는 일

- RabbitMQ `notification.events` 큐에서 좋아요·답글·가입 등 이벤트를 받아 알림으로 저장
- SSE(Server-Sent Events)로 접속 중인 사용자에게 실시간 전송
- 같은 이벤트가 두 번 와도 알림이 한 번만 생기도록 멱등하게 처리
- JWT는 공개키로 검증만 하고, 토큰 버전(`TV:{userId}`)은 Redis에서 읽기 전용으로 확인 (Redis를 못 읽으면 통과)

## 실행

- 포트: `8084`
- DB: `notification_db`
- 필요한 환경 변수: `DB_PASSWORD`, `RABBITMQ_PASSWORD`, `JWT_PUBLIC_KEY`

```bash
./gradlew bootRun
./gradlew test
```

## 관련 문서

- [API 명세](https://miniature-maple-90d.notion.site/API-420f13bfc3e8814eb76dc7a60ed0bb94)
