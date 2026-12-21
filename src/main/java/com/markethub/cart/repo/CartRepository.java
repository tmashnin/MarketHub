package com.markethub.cart.repo;

import com.markethub.cart.domain.Cart;
import java.util.Optional;
import java.util.UUID;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CartRepository extends JpaRepository<Cart, UUID> {
    Optional<Cart> findFirstByOwner_IdOrderByIdDesc(UUID ownerId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from Cart c where c.id = :id and c.owner.id = :ownerId")
    Optional<Cart> findOwnedForUpdate(@Param("id") UUID id, @Param("ownerId") UUID ownerId);

    @Query("select c from Cart c where c.id = :id and c.owner.id = :ownerId")
    Optional<Cart> findOwned(@Param("id") UUID id, @Param("ownerId") UUID ownerId);
}
