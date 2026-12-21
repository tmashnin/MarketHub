package com.markethub.outbox.repo;

import com.markethub.outbox.domain.OutboxEvent;
import com.markethub.outbox.domain.OutboxStatus;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface OutboxEventRepository extends JpaRepository<OutboxEvent, UUID> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select e from OutboxEvent e where e.status = :status and e.availableAt <= :now order by e.createdAt")
    List<OutboxEvent> lockPending(@Param("status") OutboxStatus status, @Param("now") Instant now, Pageable pageable);
}
