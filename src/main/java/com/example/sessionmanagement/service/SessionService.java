package com.example.sessionmanagement.service;

import com.example.sessionmanagement.dto.SessionEventRequest;
import com.example.sessionmanagement.dto.SessionResponse;
import com.example.sessionmanagement.entity.Session;
import com.example.sessionmanagement.enums.EventType;
import com.example.sessionmanagement.enums.SessionStatus;
import com.example.sessionmanagement.exception.SessionConflictException;
import com.example.sessionmanagement.exception.SessionNotFoundException;
import com.example.sessionmanagement.repository.SessionRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class SessionService {

    private static final Logger log = LoggerFactory.getLogger(SessionService.class);

    private final SessionRepository repository;

    public SessionService(SessionRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public SessionResponse processEvent(SessionEventRequest request) {
        validateBusinessRules(request);

        return switch (request.getEventType()) {
            case START -> processStart(request);
            case UPDATE -> processUpdate(request);
            case STOP -> processStop(request);
        };
    }

    private SessionResponse processStart(SessionEventRequest request) {
        String nasIp = request.getNasIp().trim();
        String sessionId = request.getSessionId().trim();

        var existing = repository.findByNasIpAndSessionId(nasIp, sessionId);

        if (existing.isPresent()) {
            log.info("Duplicate START received: nasIp={}, sessionId={}", nasIp, sessionId);
            return SessionResponse.from(existing.get());
        }

        Session session = new Session();
        session.setSessionId(sessionId);
        session.setUsername(request.getUsername().trim());
        session.setNasIp(nasIp);
        session.setIpAddress(clean(request.getIpAddress()));
        session.setStatus(SessionStatus.ACTIVE);
        session.setStartTime(request.getEventTime());
        session.setLastUpdateTime(request.getEventTime());
        session.setCreatedAt(LocalDateTime.now());
        session.setUpdatedAt(LocalDateTime.now());
        session.setVersion(0L);

        try {
            Session saved = repository.saveAndFlush(session);

            log.info("Session created: nasIp={}, sessionId={}", nasIp, sessionId);

            return SessionResponse.from(saved);
        } catch (DataIntegrityViolationException ex) {
            /*
             * Another request inserted the same nasIp + sessionId between
             * our initial SELECT and INSERT. The DB unique constraint wins.
             */
            return SessionResponse.from(
                    repository.findByNasIpAndSessionId(nasIp, sessionId)
                            .orElseThrow(() ->
                                    new SessionConflictException(
                                            "Concurrent START conflict. Please retry."
                                    ))
            );
        }
    }

    private SessionResponse processUpdate(SessionEventRequest request) {
        Session session = findSession(request);

        if (session.getStatus() == SessionStatus.TERMINATED) {
            throw new SessionConflictException("Session is already terminated");
        }

        if (request.getEventTime().isAfter(session.getLastUpdateTime())) {
            session.setLastUpdateTime(request.getEventTime());
        }

        session.setUpdatedAt(LocalDateTime.now());

        try {
            Session saved = repository.saveAndFlush(session);

            log.info("Session updated: nasIp={}, sessionId={}",
                    request.getNasIp(), request.getSessionId());

            return SessionResponse.from(saved);
        } catch (OptimisticLockingFailureException ex) {
            throw new SessionConflictException(
                    "Session was modified concurrently. Please retry the event"
            );
        }
    }

    private SessionResponse processStop(SessionEventRequest request) {
        Session session = findSession(request);

        if (session.getStatus() == SessionStatus.TERMINATED) {
            log.info("Duplicate STOP received: nasIp={}, sessionId={}",
                    request.getNasIp(), request.getSessionId());

            return SessionResponse.from(session);
        }

        session.setStatus(SessionStatus.TERMINATED);

        if (request.getEventTime().isAfter(session.getLastUpdateTime())) {
            session.setLastUpdateTime(request.getEventTime());
        }

        session.setStopTime(request.getEventTime());
        session.setUpdatedAt(LocalDateTime.now());

        try {
            Session saved = repository.saveAndFlush(session);

            log.info("Session terminated: nasIp={}, sessionId={}",
                    request.getNasIp(), request.getSessionId());

            return SessionResponse.from(saved);
        } catch (OptimisticLockingFailureException ex) {
            throw new SessionConflictException(
                    "Session was modified concurrently. Please retry the event"
            );
        }
    }

    @Transactional(readOnly = true)
    public Page<SessionResponse> getActiveSessions(Pageable pageable) {
        return repository
                .findByStatusOrderByLastUpdateTimeDesc(
                        SessionStatus.ACTIVE,
                        pageable
                )
                .map(SessionResponse::from);
    }

    @Transactional(readOnly = true)
    public SessionResponse getSession(String nasIp, String sessionId) {
        return SessionResponse.from(
                findSession(nasIp.trim(), sessionId.trim())
        );
    }

    @Transactional(readOnly = true)
    public List<SessionResponse> getUserHistory(String username) {
        return repository
                .findByUsernameOrderByStartTimeDesc(username.trim())
                .stream()
                .map(SessionResponse::from)
                .toList();
    }

    private Session findSession(SessionEventRequest request) {
        return findSession(
                request.getNasIp().trim(),
                request.getSessionId().trim()
        );
    }

    private Session findSession(String nasIp, String sessionId) {
        return repository
                .findByNasIpAndSessionId(nasIp, sessionId)
                .orElseThrow(() ->
                        new SessionNotFoundException(
                                "Session not found for nasIp=" +
                                nasIp + ", sessionId=" + sessionId
                        ));
    }

    private void validateBusinessRules(SessionEventRequest request) {
        if (request.getEventType() == EventType.START &&
                (request.getUsername() == null ||
                        request.getUsername().isBlank())) {
            throw new IllegalArgumentException(
                    "username is required for START"
            );
        }
    }

    private String clean(String value) {
        return value == null || value.isBlank()
                ? null
                : value.trim();
    }
}
