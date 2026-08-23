package com.example.sessionmanagement.repository;

import com.example.sessionmanagement.entity.Session;
import com.example.sessionmanagement.enums.SessionStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface SessionRepository extends JpaRepository<Session, Long> {

	Optional<Session> findByNasIpAndSessionId(String nasIp, String sessionId);

	Page<Session> findByStatusOrderByLastUpdateTimeDesc(SessionStatus status, Pageable pageable);

	List<Session> findByUsernameOrderByStartTimeDesc(String username);
}
