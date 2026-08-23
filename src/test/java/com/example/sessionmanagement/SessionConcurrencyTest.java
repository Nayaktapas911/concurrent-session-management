package com.example.sessionmanagement;

import com.example.sessionmanagement.dto.SessionEventRequest;
import com.example.sessionmanagement.enums.EventType;
import com.example.sessionmanagement.repository.SessionRepository;
import com.example.sessionmanagement.service.SessionService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;

import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest
class SessionConcurrencyTest {

    @Autowired
    private SessionService service;

    @Autowired
    private SessionRepository repository;

    @BeforeEach
    void cleanDatabase() {
        repository.deleteAll();
    }

    @Test
    void simultaneousStartsShouldCreateOnlyOneSession()
            throws Exception {

        int threadCount = 10;

        ExecutorService executor =
                Executors.newFixedThreadPool(threadCount);

        CountDownLatch ready =
                new CountDownLatch(threadCount);

        CountDownLatch go =
                new CountDownLatch(1);

        List<Future<?>> futures =
                new ArrayList<>();

        for (int i = 0; i < threadCount; i++) {

            futures.add(
                    executor.submit(() -> {

                        ready.countDown();

                        go.await();

                        SessionEventRequest request =
                                new SessionEventRequest();

                        request.setSessionId("CONCURRENT-001");
                        request.setUsername("user01");
                        request.setNasIp("192.168.10.5");
                        request.setIpAddress("10.20.30.40");
                        request.setEventType(EventType.START);
                        request.setEventTime(
                                LocalDateTime.parse(
                                        "2026-08-21T10:30:00"
                                )
                        );

                        service.processEvent(request);

                        return null;
                    })
            );
        }

        ready.await(5, TimeUnit.SECONDS);

        go.countDown();

        for (Future<?> future : futures) {
            try {
                future.get(10, TimeUnit.SECONDS);
            } catch (ExecutionException e) {
                e.getCause().printStackTrace();
                throw e;
            }
        }

        executor.shutdown();

        assertEquals(1, repository.count());
    }
}
