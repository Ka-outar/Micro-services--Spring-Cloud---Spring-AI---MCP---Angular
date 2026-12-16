package net.misbah.creditservice.repository;

import net.misbah.creditservice.entities.CreditRequest;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface CreditRequestRepository extends JpaRepository<CreditRequest, Long> {
    Optional<CreditRequest> findByReference(String reference);

    boolean existsByReference(String reference);

    List<CreditRequest> findByCustomerIdOrderByCreatedAtDesc(String customerId);

    @Query("select c from CreditRequest c where c.createdAt >= :from and c.createdAt < :to order by c.createdAt desc")
    List<CreditRequest> findInPeriod(@Param("from") Instant from, @Param("to") Instant to);
}
