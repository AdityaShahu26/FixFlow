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
}