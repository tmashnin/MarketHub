package com.markethub.orders.repo;

import com.markethub.orders.domain.CustomerOrder;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.EntityGraph;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CustomerOrderRepository extends JpaRepository<CustomerOrder, UUID> {
    @EntityGraph(attributePaths = "items")
    Optional<CustomerOrder> findByIdAndOwner_Id(UUID id, UUID ownerId);
    @EntityGraph(attributePaths = "items")
    Optional<CustomerOrder> findById(UUID id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select o from CustomerOrder o where o.id = :id and o.owner.id = :ownerId")
    Optional<CustomerOrder> findLockedByIdAndOwner(@Param("id") UUID id, @Param("ownerId") UUID ownerId);
}
