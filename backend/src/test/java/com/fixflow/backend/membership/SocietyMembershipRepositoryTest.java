package com.fixflow.backend.membership;

import com.fixflow.backend.society.Society;
import com.fixflow.backend.society.SocietyRepository;
import com.fixflow.backend.user.User;
import com.fixflow.backend.user.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.dao.DataIntegrityViolationException;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
public class SocietyMembershipRepositoryTest {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private SocietyRepository societyRepository;

    @Autowired
    private SocietyMembershipRepository membershipRepository;

    private SocietyMembership newMembership(String email, MembershipStatus status) {
        User user = userRepository.save(
                new User("Test Resident", email, "hashed-password", "9876543210"));
        Society society = societyRepository.save(
                new Society("Green Valley", null, "Plot 12", "Pune", "Maharashtra", "411045"));
        return new SocietyMembership(user, society, MembershipRole.RESIDENT, status);
    }

    @Test
    void shouldStoreRejectionReasonOnRejectedMembership() {

        SocietyMembership membership = newMembership("rejected@test.com", MembershipStatus.REJECTED);
        membership.setRejectionReason("We could not verify your flat");

        SocietyMembership saved = membershipRepository.saveAndFlush(membership);

        assertEquals("We could not verify your flat", saved.getRejectionReason());
    }

    @Test
    void shouldRefuseRejectionReasonOnPendingMembership() {

        SocietyMembership membership = newMembership("pending@test.com", MembershipStatus.PENDING);
        membership.setRejectionReason("This should not be allowed");

        // The V4 CHECK constraint must stop a reason on a row that is not REJECTED
        assertThrows(DataIntegrityViolationException.class,
                () -> membershipRepository.saveAndFlush(membership));
    }
    @Test
    void findByIdAndSocietyIdForUpdate_shouldOnlyFindMembershipInThatSociety() {

        SocietyMembership saved = membershipRepository.saveAndFlush(
                newMembership("lock@test.com", MembershipStatus.PENDING));
        Long societyId = saved.getSociety().getId();

        assertTrue(membershipRepository
                .findByIdAndSocietyIdForUpdate(saved.getId(), societyId).isPresent());

        // The right membership ID with a different society must find nothing
        assertTrue(membershipRepository
                .findByIdAndSocietyIdForUpdate(saved.getId(), societyId + 1000).isEmpty());
    }
    @Test
    void findBySocietyIdOrderByUserFullNameAsc_shouldReturnOnlyThatSocietyMembersSortedByName() {

        Society societyA = societyRepository.save(
                new Society("Society A", null, "Plot 1", "Pune", "Maharashtra", "411045"));
        Society societyB = societyRepository.save(
                new Society("Society B", null, "Plot 2", "Pune", "Maharashtra", "411045"));

        membershipRepository.save(new SocietyMembership(
                userRepository.save(new User("Chitra", "chitra@test.com", "hashed-password", "9876543210")),
                societyA, MembershipRole.RESIDENT, MembershipStatus.PENDING));
        membershipRepository.save(new SocietyMembership(
                userRepository.save(new User("Asha", "asha@test.com", "hashed-password", "9876543210")),
                societyA, MembershipRole.SOCIETY_MANAGER, MembershipStatus.ACTIVE));
        membershipRepository.save(new SocietyMembership(
                userRepository.save(new User("Dev", "dev@test.com", "hashed-password", "9876543210")),
                societyB, MembershipRole.RESIDENT, MembershipStatus.ACTIVE));

        List<SocietyMembership> result =
                membershipRepository.findBySocietyIdOrderByUserFullNameAsc(societyA.getId());

        List<String> names = result.stream().map(m -> m.getUser().getFullName()).toList();

        // Dev Society B ka hai, isliye nahi aana chahiye. Baaki A se Z sorted hone chahiye
        assertEquals(List.of("Asha", "Chitra"), names);
    }
    @Test
    void findByUserIdAndSocietyIdAndStatus_shouldOnlyMatchTheGivenStatus() {

        SocietyMembership pending = membershipRepository.saveAndFlush(
                newMembership("status@test.com", MembershipStatus.PENDING));
        Long userId = pending.getUser().getId();
        Long societyId = pending.getSociety().getId();

        assertTrue(membershipRepository
                .findByUserIdAndSocietyIdAndStatus(userId, societyId, MembershipStatus.PENDING).isPresent());
        assertTrue(membershipRepository
                .findByUserIdAndSocietyIdAndStatus(userId, societyId, MembershipStatus.ACTIVE).isEmpty());
    }
}