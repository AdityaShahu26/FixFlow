package com.fixflow.backend.property;

import com.fixflow.backend.building.Building;
import com.fixflow.backend.building.BuildingRepository;
import com.fixflow.backend.membership.MembershipRole;
import com.fixflow.backend.membership.MembershipStatus;
import com.fixflow.backend.membership.SocietyMembership;
import com.fixflow.backend.membership.SocietyMembershipRepository;
import com.fixflow.backend.society.Society;
import com.fixflow.backend.society.SocietyRepository;
import com.fixflow.backend.user.User;
import com.fixflow.backend.user.UserRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.dao.DataIntegrityViolationException;

import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
public class MembershipApartmentRepositoryTest {

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private SocietyRepository societyRepository;

    @Autowired
    private SocietyMembershipRepository membershipRepository;

    @Autowired
    private BuildingRepository buildingRepository;

    @Autowired
    private ApartmentRepository apartmentRepository;

    @Autowired
    private MembershipApartmentRepository membershipApartmentRepository;

    private User saveUser(String email) {
        return userRepository.save(new User("Test Resident", email, "hashed-password", "9876543210"));
    }

    private Society saveSociety(String name) {
        return societyRepository.save(
                new Society(name, null, "Plot 12", "Pune", "Maharashtra", "411045"));
    }

    private SocietyMembership saveMembership(User user, Society society) {
        return membershipRepository.save(new SocietyMembership(
                user, society, MembershipRole.RESIDENT, MembershipStatus.ACTIVE));
    }

    private Apartment saveApartment(Society society, String buildingName, String flatNumber) {
        Building building = buildingRepository.save(new Building(society, buildingName));
        return apartmentRepository.save(new Apartment(building, flatNumber, 1));
    }

    @Test
    void shouldInsertLinkAndReadItBack() {

        Society society = saveSociety("Green Valley");
        SocietyMembership membership = saveMembership(saveUser("resident1@test.com"), society);
        Apartment apartment = saveApartment(society, "Tower A", "101");

        MembershipApartment saved = membershipApartmentRepository.saveAndFlush(
                new MembershipApartment(membership, apartment,
                        ApartmentRelationship.TENANT, Instant.now()));

        // Detach everything so the next read really comes from the database
        entityManager.clear();

        MembershipApartment found =
                membershipApartmentRepository.findById(saved.getId()).orElseThrow();

        assertEquals(membership.getId(), found.getMembershipId());
        assertEquals(apartment.getId(), found.getApartmentId());
        assertEquals(society.getId(), found.getSocietyId());
        assertEquals(ApartmentRelationship.TENANT, found.getRelationship());
        assertNull(found.getValidUntil());
        assertNotNull(found.getCreatedAt());

        // The read-only associations must resolve through the composite keys too
        assertEquals(membership.getId(), found.getMembership().getId());
        assertEquals("101", found.getApartment().getFlatNumber());
    }

    @Test
    void shouldRejectLinkBetweenMembershipAndApartmentOfDifferentSocieties() {

        Society societyA = saveSociety("Society A");
        Society societyB = saveSociety("Society B");

        SocietyMembership membershipInA = saveMembership(saveUser("resident2@test.com"), societyA);
        Apartment apartmentInB = saveApartment(societyB, "Tower B", "201");

        // The composite foreign key (apartment_id, society_id) must refuse this
        assertThrows(DataIntegrityViolationException.class,
                () -> membershipApartmentRepository.saveAndFlush(
                        new MembershipApartment(membershipInA, apartmentInB,
                                ApartmentRelationship.OWNER, Instant.now())));
    }

    @Test
    void shouldRejectSecondActiveLinkForTheSameMembershipAndApartment() {

        Society society = saveSociety("Green Valley");
        SocietyMembership membership = saveMembership(saveUser("resident3@test.com"), society);
        Apartment apartment = saveApartment(society, "Tower A", "102");

        membershipApartmentRepository.saveAndFlush(new MembershipApartment(
                membership, apartment, ApartmentRelationship.OWNER, Instant.now()));

        // The partial unique index (valid_until IS NULL) must refuse a second active link
        assertThrows(DataIntegrityViolationException.class,
                () -> membershipApartmentRepository.saveAndFlush(new MembershipApartment(
                        membership, apartment, ApartmentRelationship.TENANT, Instant.now())));
    }

    private SocietyMembership saveMembership(User user, Society society, MembershipStatus status) {
        return membershipRepository.save(new SocietyMembership(
                user, society, MembershipRole.RESIDENT, status));
    }

    @Test
    void findOpenLinks_shouldReturnOnlyPendingResidentLinksOfTheRequestedSociety() {

        Society societyA = saveSociety("Society A");
        Society societyB = saveSociety("Society B");

        SocietyMembership inA = saveMembership(
                saveUser("applicant-a@test.com"), societyA, MembershipStatus.PENDING);
        Apartment flatA = saveApartment(societyA, "Tower A", "101");
        membershipApartmentRepository.save(new MembershipApartment(
                inA, flatA, ApartmentRelationship.TENANT, Instant.now()));

        SocietyMembership inB = saveMembership(
                saveUser("applicant-b@test.com"), societyB, MembershipStatus.PENDING);
        Apartment flatB = saveApartment(societyB, "Tower B", "201");
        membershipApartmentRepository.save(new MembershipApartment(
                inB, flatB, ApartmentRelationship.OWNER, Instant.now()));

        entityManager.flush();
        entityManager.clear();

        List<MembershipApartment> result = membershipApartmentRepository.findOpenLinks(
                societyA.getId(), MembershipRole.RESIDENT, MembershipStatus.PENDING);

        assertEquals(1, result.size());
        MembershipApartment link = result.get(0);
        assertEquals("applicant-a@test.com", link.getMembership().getUser().getEmail());
        assertEquals("101", link.getApartment().getFlatNumber());
        assertEquals("Tower A", link.getApartment().getBuilding().getName());
        assertEquals(ApartmentRelationship.TENANT, link.getRelationship());
    }

    @Test
    void findOpenLinks_shouldExcludeNonPendingMembershipsAndClosedLinks() {

        Society society = saveSociety("Society C");

        SocietyMembership active = saveMembership(
                saveUser("active@test.com"), society, MembershipStatus.ACTIVE);
        Apartment flat1 = saveApartment(society, "Tower C", "301");
        membershipApartmentRepository.save(new MembershipApartment(
                active, flat1, ApartmentRelationship.OWNER, Instant.now()));

        SocietyMembership pendingClosed = saveMembership(
                saveUser("closed@test.com"), society, MembershipStatus.PENDING);
        Apartment flat2 = saveApartment(society, "Tower D", "302");
        MembershipApartment closedLink = new MembershipApartment(
                pendingClosed, flat2, ApartmentRelationship.OWNER,
                Instant.parse("2026-12-01T00:00:00Z"));
        closedLink.setValidUntil(Instant.parse("2026-12-02T00:00:00Z"));
        membershipApartmentRepository.save(closedLink);

        entityManager.flush();
        entityManager.clear();

        List<MembershipApartment> result = membershipApartmentRepository.findOpenLinks(
                society.getId(), MembershipRole.RESIDENT, MembershipStatus.PENDING);

        assertTrue(result.isEmpty());
    }

    @Test
    void findOpenLinksWithApartment_shouldReturnOnlyOpenLinksOfThatMembershipSortedByBuildingAndFlat() {

        Society society = saveSociety("Society M");
        SocietyMembership mine = saveMembership(saveUser("mine@test.com"), society);
        SocietyMembership other = saveMembership(saveUser("other@test.com"), society);

        Apartment inTowerB = saveApartment(society, "Tower B", "201");
        Apartment inTowerA = saveApartment(society, "Tower A", "102");
        Apartment closedFlat = saveApartment(society, "Tower C", "301");
        Apartment othersFlat = saveApartment(society, "Tower D", "401");

        membershipApartmentRepository.save(new MembershipApartment(
                mine, inTowerB, ApartmentRelationship.OWNER, Instant.now()));
        membershipApartmentRepository.save(new MembershipApartment(
                mine, inTowerA, ApartmentRelationship.TENANT, Instant.now()));

        MembershipApartment closed = new MembershipApartment(
                mine, closedFlat, ApartmentRelationship.OWNER, Instant.parse("2026-12-01T00:00:00Z"));
        closed.setValidUntil(Instant.parse("2026-12-02T00:00:00Z"));
        membershipApartmentRepository.save(closed);

        membershipApartmentRepository.save(new MembershipApartment(
                other, othersFlat, ApartmentRelationship.OWNER, Instant.now()));

        entityManager.flush();
        entityManager.clear();

        List<MembershipApartment> result =
                membershipApartmentRepository.findOpenLinksWithApartment(mine.getId());

        // Band link aur dusre ka link nahi aayega, baaki Tower A phir Tower B
        assertEquals(2, result.size());
        assertEquals("Tower A", result.get(0).getApartment().getBuilding().getName());
        assertEquals("102", result.get(0).getApartment().getFlatNumber());
        assertEquals("Tower B", result.get(1).getApartment().getBuilding().getName());
    }
}