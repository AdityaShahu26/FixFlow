package com.fixflow.backend.ticket;

import com.fixflow.backend.building.Building;
import com.fixflow.backend.building.BuildingRepository;
import com.fixflow.backend.membership.MembershipRole;
import com.fixflow.backend.membership.MembershipStatus;
import com.fixflow.backend.membership.SocietyMembership;
import com.fixflow.backend.membership.SocietyMembershipRepository;
import com.fixflow.backend.property.Apartment;
import com.fixflow.backend.property.ApartmentRepository;
import com.fixflow.backend.society.Society;
import com.fixflow.backend.society.SocietyRepository;
import com.fixflow.backend.user.User;
import com.fixflow.backend.user.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;

import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
public class TicketRepositoryTest {

    private static final String RAW_INSERT = """
            INSERT INTO tickets (society_id, apartment_id, location, title, description,
                                 status, created_by_membership_id, assigned_to_membership_id)
            VALUES (?, ?, ?, 'Title', 'Description', ?, ?, ?)
            """;

    @Autowired
    private TicketRepository ticketRepository;

    @Autowired
    private SocietyRepository societyRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private SocietyMembershipRepository membershipRepository;

    @Autowired
    private BuildingRepository buildingRepository;

    @Autowired
    private ApartmentRepository apartmentRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private Society saveSociety(String name) {
        return societyRepository.saveAndFlush(
                new Society(name, null, "Plot 1", "Pune", "Maharashtra", "411045"));
    }

    private SocietyMembership saveMembership(Society society, String email, MembershipRole role) {
        User user = userRepository.saveAndFlush(
                new User("Test User", email, "hashed-password", "9876543210"));
        return membershipRepository.saveAndFlush(
                new SocietyMembership(user, society, role, MembershipStatus.ACTIVE));
    }

    private Apartment saveApartment(Society society, String flatNumber) {
        Building building = buildingRepository.saveAndFlush(new Building(society, "Tower A"));
        return apartmentRepository.saveAndFlush(new Apartment(building, flatNumber, 1));
    }

    @Test
    void shouldSaveResidentTicketForAFlatAndReadItBack() {

        Society society = saveSociety("Society A");
        SocietyMembership resident = saveMembership(society, "res1@test.com", MembershipRole.RESIDENT);
        Apartment flat = saveApartment(society, "101");

        Ticket saved = ticketRepository.saveAndFlush(new Ticket(
                society.getId(), flat.getId(), null, "Tap leaking", "Kitchen tap leaks", resident.getId()));

        Ticket found = ticketRepository.findById(saved.getId()).orElseThrow();

        assertEquals(society.getId(), found.getSocietyId());
        assertEquals(flat.getId(), found.getApartmentId());
        assertEquals(resident.getId(), found.getCreatedByMembershipId());
        assertEquals(TicketStatus.OPEN, found.getStatus());
        assertNull(found.getAssignedToMembershipId());
        assertNotNull(found.getCreatedAt());
    }

    @Test
    void shouldSaveCommonAreaTicketWithoutAFlat() {

        Society society = saveSociety("Society A");
        SocietyMembership manager = saveMembership(society, "mgr1@test.com", MembershipRole.SOCIETY_MANAGER);

        Ticket saved = ticketRepository.saveAndFlush(new Ticket(
                society.getId(), null, "Tower A lift", "Lift stuck", "Stuck on floor 2", manager.getId()));

        Ticket found = ticketRepository.findById(saved.getId()).orElseThrow();

        assertNull(found.getApartmentId());
        assertEquals("Tower A lift", found.getLocation());
    }

    @Test
    void shouldRefuseTicketWithNeitherFlatNorLocation() {

        Society society = saveSociety("Society A");
        SocietyMembership manager = saveMembership(society, "mgr2@test.com", MembershipRole.SOCIETY_MANAGER);

        // chk_tickets_place: raw SQL, so the Java constructor check cannot help us here
        assertThrows(DataIntegrityViolationException.class, () -> jdbcTemplate.update(
                RAW_INSERT, society.getId(), null, "   ", "OPEN", manager.getId(), null));
    }

    @Test
    void shouldRefuseApartmentFromAnotherSociety() {

        Society societyA = saveSociety("Society A");
        Society societyB = saveSociety("Society B");
        SocietyMembership residentInA = saveMembership(societyA, "res2@test.com", MembershipRole.RESIDENT);
        Apartment flatInB = saveApartment(societyB, "201");

        // fk_tickets_apartment (apartment_id, society_id)
        assertThrows(DataIntegrityViolationException.class, () -> jdbcTemplate.update(
                RAW_INSERT, societyA.getId(), flatInB.getId(), null, "OPEN", residentInA.getId(), null));
    }

    @Test
    void shouldRefuseCreatorFromAnotherSociety() {

        Society societyA = saveSociety("Society A");
        Society societyB = saveSociety("Society B");
        SocietyMembership managerInB = saveMembership(societyB, "mgr3@test.com", MembershipRole.SOCIETY_MANAGER);

        // fk_tickets_created_by (created_by_membership_id, society_id)
        assertThrows(DataIntegrityViolationException.class, () -> jdbcTemplate.update(
                RAW_INSERT, societyA.getId(), null, "Tower A lift", "OPEN", managerInB.getId(), null));
    }

    @Test
    void shouldRefuseAssignedStatusWithoutATechnician() {

        Society society = saveSociety("Society A");
        SocietyMembership manager = saveMembership(society, "mgr4@test.com", MembershipRole.SOCIETY_MANAGER);

        // chk_tickets_assignment: ASSIGNED needs someone assigned
        assertThrows(DataIntegrityViolationException.class, () -> jdbcTemplate.update(
                RAW_INSERT, society.getId(), null, "Tower A lift", "ASSIGNED", manager.getId(), null));
    }

    @Test
    void shouldRefuseOpenStatusWithATechnician() {

        Society society = saveSociety("Society A");
        SocietyMembership manager = saveMembership(society, "mgr5@test.com", MembershipRole.SOCIETY_MANAGER);
        SocietyMembership technician = saveMembership(society, "tech1@test.com", MembershipRole.TECHNICIAN);

        // chk_tickets_assignment: an OPEN ticket must not have a technician
        assertThrows(DataIntegrityViolationException.class, () -> jdbcTemplate.update(
                RAW_INSERT, society.getId(), null, "Tower A lift", "OPEN", manager.getId(), technician.getId()));
    }
}