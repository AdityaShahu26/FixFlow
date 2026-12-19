package com.fixflow.backend.ticket;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TicketRepository extends JpaRepository<Ticket, Long> {

    List<Ticket> findBySocietyIdOrderByCreatedAtDesc(Long societyId);

    List<Ticket> findBySocietyIdAndCreatedByMembershipIdOrderByCreatedAtDesc(
            Long societyId, Long createdByMembershipId);

    List<Ticket> findBySocietyIdAndAssignedToMembershipIdOrderByCreatedAtDesc(
            Long societyId, Long assignedToMembershipId);

}