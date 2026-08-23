package com.example.sessionmanagement;

import com.example.sessionmanagement.dto.SessionEventRequest;
import com.example.sessionmanagement.dto.SessionResponse;
import com.example.sessionmanagement.enums.EventType;
import com.example.sessionmanagement.enums.SessionStatus;
import com.example.sessionmanagement.exception.SessionConflictException;
import com.example.sessionmanagement.exception.SessionNotFoundException;
import com.example.sessionmanagement.repository.SessionRepository;
import com.example.sessionmanagement.service.SessionService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.PageRequest;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class SessionServiceTest {

    @Autowired
    private SessionService service;

    @Autowired
    private SessionRepository repository;

    @BeforeEach
    void cleanDatabase() {
        repository.deleteAll();
    }

    @Test
    void successfulStart() {
        SessionResponse response = service.processEvent(
                event(
                        "ABC123",
                        "user01",
                        "192.168.10.5",
                        EventType.START,
                        "2026-08-21T10:30:00"
                )
        );

        assertEquals("ABC123", response.sessionId());
        assertEquals(SessionStatus.ACTIVE, response.status());
        assertEquals(1, repository.count());
    }

    @Test
    void duplicateStartDoesNotCreateDuplicate() {
        SessionEventRequest request = event(
                "ABC123",
                "user01",
                "192.168.10.5",
                EventType.START,
                "2026-08-21T10:30:00"
        );

        service.processEvent(request);
        service.processEvent(request);

        assertEquals(1, repository.count());
    }

    @Test
    void successfulUpdate() {
        service.processEvent(
                event(
                        "ABC123",
                        "user01",
                        "192.168.10.5",
                        EventType.START,
                        "2026-08-21T10:30:00"
                )
        );

        SessionResponse response = service.processEvent(
                event(
                        "ABC123",
                        "user01",
                        "192.168.10.5",
                        EventType.UPDATE,
                        "2026-08-21T10:40:00"
                )
        );

        assertEquals(SessionStatus.ACTIVE, response.status());
        assertEquals(
                LocalDateTime.parse("2026-08-21T10:40:00"),
                response.lastUpdateTime()
        );
    }

    @Test
    void updateMissingSessionReturnsNotFound() {
        assertThrows(
                SessionNotFoundException.class,
                () -> service.processEvent(
                        event(
                                "MISSING",
                                "user01",
                                "192.168.10.5",
                                EventType.UPDATE,
                                "2026-08-21T10:40:00"
                        )
                )
        );
    }

    @Test
    void successfulStop() {
        service.processEvent(
                event(
                        "ABC123",
                        "user01",
                        "192.168.10.5",
                        EventType.START,
                        "2026-08-21T10:30:00"
                )
        );

        SessionResponse response = service.processEvent(
                event(
                        "ABC123",
                        "user01",
                        "192.168.10.5",
                        EventType.STOP,
                        "2026-08-21T11:00:00"
                )
        );

        assertEquals(SessionStatus.TERMINATED, response.status());
        assertEquals(
                LocalDateTime.parse("2026-08-21T11:00:00"),
                response.stopTime()
        );
    }

    @Test
    void duplicateStopIsSafe() {
        service.processEvent(
                event(
                        "ABC123",
                        "user01",
                        "192.168.10.5",
                        EventType.START,
                        "2026-08-21T10:30:00"
                )
        );

        service.processEvent(
                event(
                        "ABC123",
                        "user01",
                        "192.168.10.5",
                        EventType.STOP,
                        "2026-08-21T11:00:00"
                )
        );

        SessionResponse response = service.processEvent(
                event(
                        "ABC123",
                        "user01",
                        "192.168.10.5",
                        EventType.STOP,
                        "2026-08-21T11:01:00"
                )
        );

        assertEquals(SessionStatus.TERMINATED, response.status());
        assertEquals(1, repository.count());
    }

    @Test
    void updateAfterStopIsRejected() {
        service.processEvent(
                event(
                        "ABC123",
                        "user01",
                        "192.168.10.5",
                        EventType.START,
                        "2026-08-21T10:30:00"
                )
        );

        service.processEvent(
                event(
                        "ABC123",
                        "user01",
                        "192.168.10.5",
                        EventType.STOP,
                        "2026-08-21T11:00:00"
                )
        );

        assertThrows(
                SessionConflictException.class,
                () -> service.processEvent(
                        event(
                                "ABC123",
                                "user01",
                                "192.168.10.5",
                                EventType.UPDATE,
                                "2026-08-21T11:10:00"
                        )
                )
        );
    }

    @Test
    void sessionLookup() {
        service.processEvent(
                event(
                        "ABC123",
                        "user01",
                        "192.168.10.5",
                        EventType.START,
                        "2026-08-21T10:30:00"
                )
        );

        SessionResponse response =
                service.getSession("192.168.10.5", "ABC123");

        assertEquals("user01", response.username());
    }

    @Test
    void activeSessionQuery() {
        service.processEvent(
                event(
                        "ABC123",
                        "user01",
                        "192.168.10.5",
                        EventType.START,
                        "2026-08-21T10:30:00"
                )
        );

        service.processEvent(
                event(
                        "ABC124",
                        "user02",
                        "192.168.10.6",
                        EventType.START,
                        "2026-08-21T10:31:00"
                )
        );

        var result =
                service.getActiveSessions(PageRequest.of(0, 20));

        assertEquals(2, result.getTotalElements());
    }

    private SessionEventRequest event(
            String sessionId,
            String username,
            String nasIp,
            EventType type,
            String time) {

        SessionEventRequest request =
                new SessionEventRequest();

        request.setSessionId(sessionId);
        request.setUsername(username);
        request.setNasIp(nasIp);
        request.setIpAddress("10.20.30.40");
        request.setEventType(type);
        request.setEventTime(LocalDateTime.parse(time));

        return request;
    }
}
