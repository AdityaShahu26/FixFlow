package com.fixflow.backend.ticket;

import com.fixflow.backend.exception.ApartmentNotFoundException;
import com.fixflow.backend.exception.InvalidTicketException;
import com.fixflow.backend.exception.SocietyAccessDeniedException;
import com.fixflow.backend.membership.MembershipRole;
import com.fixflow.backend.membership.SocietyAccessService;
import com.fixflow.backend.membership.SocietyMembership;
import com.fixflow.backend.property.ApartmentRepository;
import com.fixflow.backend.property.MembershipApartmentRepository;
import com.fixflow.backend.ticket.dto.CreateTicketRequest;
import com.fixflow.backend.ticket.dto.TicketResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class TicketService {

    private final TicketRepository ticketRepository;
    private final ApartmentRepository apartmentRepository;
    private final MembershipApartmentRepository membershipApartmentRepository;
    private final SocietyAccessService societyAccessService;

    public TicketService(
            TicketRepository ticketRepository,
            ApartmentRepository apartmentRepository,
            MembershipApartmentRepository membershipApartmentRepository,
            SocietyAccessService societyAccessService) {
        this.ticketRepository = ticketRepository;
        this.apartmentRepository = apartmentRepository;
        this.membershipApartmentRepository = membershipApartmentRepository;
        this.societyAccessService = societyAccessService;
    }

    @Transactional
    public TicketResponse create(Long userId, Long societyId, CreateTicketRequest request) {

        // 1. Permission sabse pehle, aur membership server nikalta hai
        SocietyMembership membership = societyAccessService.requireActiveMember(userId, societyId);

        // 2. Technician ticket nahi banata
        if (membership.getRole() == MembershipRole.TECHNICIAN) {
            throw new SocietyAccessDeniedException("Technicians cannot create tickets");
        }

        // 3. Input saaf karo
        String title = request.title().trim();
        String description = request.description().trim();
        Long apartmentId = request.apartmentId();
        String location = request.location() == null ? null : request.location().trim();
        if (location != null && location.isEmpty()) {
            location = null;
        }

        // 4. Role ke hisaab se rules
        if (membership.getRole() == MembershipRole.RESIDENT) {

            if (apartmentId == null) {
                throw new InvalidTicketException("Apartment is required");
            }

            boolean isMyFlat = membershipApartmentRepository
                    .existsByMembershipIdAndApartmentIdAndValidUntilIsNull(
                            membership.getId(), apartmentId);

            if (!isMyFlat) {
                throw new ApartmentNotFoundException("Apartment not found");
            }

        } else { // SOCIETY_MANAGER

            if (apartmentId == null && location == null) {
                throw new InvalidTicketException("Provide an apartment or a location");
            }

            if (apartmentId != null
                    && !apartmentRepository.existsByIdAndSocietyId(apartmentId, societyId)) {
                throw new ApartmentNotFoundException("Apartment not found");
            }
        }

        // 5. Save
        Ticket saved = ticketRepository.saveAndFlush(new Ticket(
                societyId, apartmentId, location, title, description, membership.getId()));

        return TicketResponse.from(saved);
    }


    @Transactional(readOnly = true)
    public List<TicketResponse> list(Long userId, Long societyId) {

        SocietyMembership membership = societyAccessService.requireActiveMember(userId, societyId);

        List<Ticket> tickets = switch (membership.getRole()) {
            case SOCIETY_MANAGER ->
                    ticketRepository.findBySocietyIdOrderByCreatedAtDesc(societyId);
            case RESIDENT ->
                    ticketRepository.findBySocietyIdAndCreatedByMembershipIdOrderByCreatedAtDesc(
                            societyId, membership.getId());
            case TECHNICIAN ->
                    ticketRepository.findBySocietyIdAndAssignedToMembershipIdOrderByCreatedAtDesc(
                            societyId, membership.getId());
        };

        return tickets.stream().map(TicketResponse::from).toList();
    }
}