package com.markethub.outbox.repo;

import com.markethub.outbox.domain.OutboxEvent;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface OutboxEventRepository extends JpaRepository<OutboxEvent, UUID> {
    List<OutboxEvent> findByOrder_Id(UUID orderId);

    @Query(value = """
        select *
        from outbox_events
        where available_at <= :now
          and (
                status = 'PENDING'
                or (status = 'PROCESSING' and claimed_until < :now)
          )
        order by created_at, id
        limit :batchSize
        for update skip locked
        """, nativeQuery = true)
    List<OutboxEvent> lockAvailable(
        @Param("now") Instant now,
        @Param("batchSize") int batchSize
    );
}
