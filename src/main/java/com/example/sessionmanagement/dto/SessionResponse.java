package com.example.sessionmanagement.dto;

import com.example.sessionmanagement.entity.Session;
import com.example.sessionmanagement.enums.SessionStatus;

import java.time.LocalDateTime;

public record SessionResponse(
        Long id,
        String sessionId,
        String username,
        String nasIp,
        String ipAddress,
        SessionStatus status,
        LocalDateTime startTime,
        LocalDateTime lastUpdateTime,
        LocalDateTime stopTime,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
    public static SessionResponse from(Session session) {
        return new SessionResponse(
                session.getId(),
                session.getSessionId(),
                session.getUsername(),
                session.getNasIp(),
                session.getIpAddress(),
                session.getStatus(),
                session.getStartTime(),
                session.getLastUpdateTime(),
                session.getStopTime(),
                session.getCreatedAt(),
                session.getUpdatedAt()
        );
    }
}
