package com.markethub.catalog.repo;

import com.markethub.catalog.domain.Product;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ProductRepository extends JpaRepository<Product, Long> {
    @EntityGraph(attributePaths = "category")
    Optional<Product> findByCodeIgnoreCase(String code);
    boolean existsByCodeIgnoreCase(String code);

    @EntityGraph(attributePaths = "category")
    @Query("""
        select p from Product p join p.category c
        where (:q is null or lower(p.name) like lower(concat('%', :q, '%'))
            or lower(p.code) like lower(concat('%', :q, '%')))
          and (:category is null or lower(c.code) = lower(:category))
        """)
    Page<Product> search(@Param("q") String q, @Param("category") String category, Pageable pageable);

    @Modifying(flushAutomatically = true)
    @Query("update Product p set p.quantity = p.quantity - :amount where p.id = :id and p.quantity >= :amount")
    int reserve(@Param("id") Long id, @Param("amount") int amount);

    @Modifying(flushAutomatically = true)
    @Query("update Product p set p.quantity = p.quantity + :amount where p.id = :id")
    int restock(@Param("id") Long id, @Param("amount") int amount);
}
