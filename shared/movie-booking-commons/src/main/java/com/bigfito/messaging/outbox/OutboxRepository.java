package com.bigfito.messaging.outbox;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface OutboxRepository extends JpaRepository<OutboxEvent, Long> {

    List<OutboxEvent> findTop100ByFailedAtIsNullOrderById();

    /**
     * Lets a single instance of each service relay events at a time, which keeps them in order.
     * PostgreSQL frees the lock when the transaction ends.
     */
    @Query(value = "select pg_try_advisory_xact_lock(hashtext(:owner))", nativeQuery = true)
    boolean tryLock(String owner);
}
