package com.example.sessionmanagement.controller;

import com.example.sessionmanagement.dto.SessionEventRequest;
import com.example.sessionmanagement.dto.SessionResponse;
import com.example.sessionmanagement.service.SessionService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/sessions")
@Validated
public class SessionController {

    private final SessionService sessionService;

    public SessionController(SessionService sessionService) {
        this.sessionService = sessionService;
    }

    @PostMapping("/events")
    public ResponseEntity<SessionResponse> processEvent(
            @Valid @RequestBody SessionEventRequest request) {

        return ResponseEntity.ok(
                sessionService.processEvent(request)
        );
    }

    @GetMapping("/active")
    public ResponseEntity<?> getActiveSessions(
            @RequestParam(defaultValue = "0")
            @Min(value = 0, message = "page must be >= 0")
            int page,

            @RequestParam(defaultValue = "20")
            @Min(value = 1, message = "size must be >= 1")
            @Max(value = 100, message = "size must be <= 100")
            int size) {

        PageRequest pageable = PageRequest.of(
                page,
                size,
                Sort.by(
                        Sort.Direction.DESC,
                        "lastUpdateTime"
                )
        );

        return ResponseEntity.ok(
                sessionService.getActiveSessions(pageable)
        );
    }

    @GetMapping("/{nasIp}/{sessionId}")
    public ResponseEntity<SessionResponse> getSession(
            @PathVariable String nasIp,
            @PathVariable String sessionId) {

        return ResponseEntity.ok(
                sessionService.getSession(nasIp, sessionId)
        );
    }

    @GetMapping("/user/{username}")
    public ResponseEntity<List<SessionResponse>> getUserHistory(
            @PathVariable String username) {

        return ResponseEntity.ok(
                sessionService.getUserHistory(username)
        );
    }
}
