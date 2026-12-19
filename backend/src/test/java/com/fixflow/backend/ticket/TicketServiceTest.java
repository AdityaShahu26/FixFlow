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
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TicketServiceTest {

    private static final Long USER_ID = 7L;
    private static final Long SOCIETY_ID = 3L;
    private static final Long MEMBERSHIP_ID = 4L;

    @Mock
    private TicketRepository ticketRepository;

    @Mock
    private ApartmentRepository apartmentRepository;

    @Mock
    private MembershipApartmentRepository membershipApartmentRepository;

    @Mock
    private SocietyAccessService societyAccessService;

    @InjectMocks
    private TicketService ticketService;

    private SocietyMembership memberWithRole(MembershipRole role) {
        SocietyMembership membership = mock(SocietyMembership.class);
        when(membership.getRole()).thenReturn(role);
        lenient().when(membership.getId()).thenReturn(MEMBERSHIP_ID);
        when(societyAccessService.requireActiveMember(USER_ID, SOCIETY_ID)).thenReturn(membership);
        return membership;
    }

    private void stubSave() {
        when(ticketRepository.saveAndFlush(any(Ticket.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    void create_shouldLetResidentCreateTicketForOwnFlatAndRecordTheirMembership() {

        memberWithRole(MembershipRole.RESIDENT);
        when(membershipApartmentRepository
                .existsByMembershipIdAndApartmentIdAndValidUntilIsNull(MEMBERSHIP_ID, 1L))
                .thenReturn(true);
        stubSave();

        TicketResponse response = ticketService.create(USER_ID, SOCIETY_ID,
                new CreateTicketRequest("  Tap leaking  ", " Kitchen tap leaks ", 1L, null));

        assertEquals(TicketStatus.OPEN, response.status());
        assertEquals("Tap leaking", response.title());
        assertEquals(1L, response.apartmentId());

        ArgumentCaptor<Ticket> captor = ArgumentCaptor.forClass(Ticket.class);
        verify(ticketRepository).saveAndFlush(captor.capture());
        assertEquals(MEMBERSHIP_ID, captor.getValue().getCreatedByMembershipId());
        assertEquals(SOCIETY_ID, captor.getValue().getSocietyId());
    }

    @Test
    void create_shouldRejectResidentTicketWithoutApartment() {

        memberWithRole(MembershipRole.RESIDENT);

        assertThrows(InvalidTicketException.class, () -> ticketService.create(USER_ID, SOCIETY_ID,
                new CreateTicketRequest("Tap", "Leak", null, "bathroom")));

        verify(ticketRepository, never()).saveAndFlush(any());
    }

    @Test
    void create_shouldGiveResidentSameNotFoundForSomeoneElsesFlatAndANonexistentFlat() {

        memberWithRole(MembershipRole.RESIDENT);
        when(membershipApartmentRepository
                .existsByMembershipIdAndApartmentIdAndValidUntilIsNull(any(), any()))
                .thenReturn(false);

        ApartmentNotFoundException someoneElses = assertThrows(ApartmentNotFoundException.class,
                () -> ticketService.create(USER_ID, SOCIETY_ID,
                        new CreateTicketRequest("Tap", "Leak", 3L, null)));
        ApartmentNotFoundException nonexistent = assertThrows(ApartmentNotFoundException.class,
                () -> ticketService.create(USER_ID, SOCIETY_ID,
                        new CreateTicketRequest("Tap", "Leak", 999L, null)));

        // Dono cases ek jaisa message, taaki flat IDs probe na ho sakein
        assertEquals(someoneElses.getMessage(), nonexistent.getMessage());
        verify(ticketRepository, never()).saveAndFlush(any());
    }

    @Test
    void create_shouldLetManagerCreateCommonAreaTicketWithLocationOnly() {

        memberWithRole(MembershipRole.SOCIETY_MANAGER);
        stubSave();

        TicketResponse response = ticketService.create(USER_ID, SOCIETY_ID,
                new CreateTicketRequest("Lift band", "Stuck", null, "  Tower A lift  "));

        assertNull(response.apartmentId());
        assertEquals("Tower A lift", response.location());
    }

    @Test
    void create_shouldRejectManagerTicketWithNeitherApartmentNorLocation() {

        memberWithRole(MembershipRole.SOCIETY_MANAGER);

        assertThrows(InvalidTicketException.class, () -> ticketService.create(USER_ID, SOCIETY_ID,
                new CreateTicketRequest("Lift", "Stuck", null, "   ")));

        verify(ticketRepository, never()).saveAndFlush(any());
    }

    @Test
    void create_shouldRejectManagerTicketForAFlatOfAnotherSociety() {

        memberWithRole(MembershipRole.SOCIETY_MANAGER);
        when(apartmentRepository.existsByIdAndSocietyId(55L, SOCIETY_ID)).thenReturn(false);

        assertThrows(ApartmentNotFoundException.class, () -> ticketService.create(USER_ID, SOCIETY_ID,
                new CreateTicketRequest("Tap", "Leak", 55L, null)));

        verify(ticketRepository, never()).saveAndFlush(any());
    }

    @Test
    void create_shouldNotLetTechnicianCreateTickets() {

        memberWithRole(MembershipRole.TECHNICIAN);

        assertThrows(SocietyAccessDeniedException.class, () -> ticketService.create(USER_ID, SOCIETY_ID,
                new CreateTicketRequest("Tap", "Leak", 1L, null)));

        verifyNoInteractions(ticketRepository, apartmentRepository, membershipApartmentRepository);
    }

    @Test
    void create_shouldThrowAndTouchNothingWhenUserIsNotAnActiveMember() {

        when(societyAccessService.requireActiveMember(USER_ID, SOCIETY_ID))
                .thenThrow(new SocietyAccessDeniedException("You do not have access to this society"));

        assertThrows(SocietyAccessDeniedException.class, () -> ticketService.create(USER_ID, SOCIETY_ID,
                new CreateTicketRequest("Tap", "Leak", 1L, null)));

        verifyNoInteractions(ticketRepository, apartmentRepository, membershipApartmentRepository);
    }

    @Test
    void list_shouldGiveManagerEveryTicketOfTheSociety() {

        memberWithRole(MembershipRole.SOCIETY_MANAGER);
        when(ticketRepository.findBySocietyIdOrderByCreatedAtDesc(SOCIETY_ID))
                .thenReturn(List.of(
                        new Ticket(SOCIETY_ID, null, "Lift", "Lift band", "Stuck", 3L),
                        new Ticket(SOCIETY_ID, 1L, null, "Tap", "Leak", 4L)));

        List<TicketResponse> result = ticketService.list(USER_ID, SOCIETY_ID);

        assertEquals(2, result.size());
        verify(ticketRepository, never())
                .findBySocietyIdAndCreatedByMembershipIdOrderByCreatedAtDesc(any(), any());
    }

    @Test
    void list_shouldGiveResidentOnlyTheirOwnTicketsUsingTheirMembershipId() {

        memberWithRole(MembershipRole.RESIDENT);
        when(ticketRepository.findBySocietyIdAndCreatedByMembershipIdOrderByCreatedAtDesc(
                SOCIETY_ID, MEMBERSHIP_ID))
                .thenReturn(List.of(new Ticket(SOCIETY_ID, 1L, null, "Tap", "Leak", MEMBERSHIP_ID)));

        List<TicketResponse> result = ticketService.list(USER_ID, SOCIETY_ID);

        assertEquals(1, result.size());
        // Resident ke liye "saari society" wali query kabhi nahi chalni chahiye
        verify(ticketRepository, never()).findBySocietyIdOrderByCreatedAtDesc(any());
    }

    @Test
    void list_shouldGiveTechnicianOnlyTicketsAssignedToThem() {

        memberWithRole(MembershipRole.TECHNICIAN);
        when(ticketRepository.findBySocietyIdAndAssignedToMembershipIdOrderByCreatedAtDesc(
                SOCIETY_ID, MEMBERSHIP_ID)).thenReturn(List.of());

        assertTrue(ticketService.list(USER_ID, SOCIETY_ID).isEmpty());

        verify(ticketRepository, never()).findBySocietyIdOrderByCreatedAtDesc(any());
    }

    @Test
    void list_shouldThrowAndNotQueryWhenUserIsNotAnActiveMember() {

        when(societyAccessService.requireActiveMember(USER_ID, SOCIETY_ID))
                .thenThrow(new SocietyAccessDeniedException("You do not have access to this society"));

        assertThrows(SocietyAccessDeniedException.class,
                () -> ticketService.list(USER_ID, SOCIETY_ID));

        verifyNoInteractions(ticketRepository);
    }

}