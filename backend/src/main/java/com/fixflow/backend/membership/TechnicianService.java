package com.fixflow.backend.membership;

import com.fixflow.backend.exception.MembershipAlreadyExistsException;
import com.fixflow.backend.exception.UserNotFoundException;
import com.fixflow.backend.membership.dto.MemberResponse;
import com.fixflow.backend.society.Society;
import com.fixflow.backend.society.SocietyRepository;
import com.fixflow.backend.user.User;
import com.fixflow.backend.user.UserRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Service
public class TechnicianService {

    private final SocietyMembershipRepository membershipRepository;
    private final SocietyRepository societyRepository;
    private final UserRepository userRepository;
    private final SocietyAccessService societyAccessService;

    public TechnicianService(
            SocietyMembershipRepository membershipRepository,
            SocietyRepository societyRepository,
            UserRepository userRepository,
            SocietyAccessService societyAccessService) {
        this.membershipRepository = membershipRepository;
        this.societyRepository = societyRepository;
        this.userRepository = userRepository;
        this.societyAccessService = societyAccessService;
    }

    @Transactional
    public MemberResponse add(Long managerUserId, Long societyId, String email) {

        // 1. Sabse pehle permission
        societyAccessService.requireActiveManager(managerUserId, societyId);

        // 2. Email ko normalize karo, phir user dhoondo
        String normalizedEmail = email.trim().toLowerCase();

        User user = userRepository.findByEmailIgnoreCase(normalizedEmail)
                .orElseThrow(() -> new UserNotFoundException(
                        "No registered user found with this email"));

        // 3. Is society mein pehle se membership nahi honi chahiye
        if (membershipRepository.findByUserIdAndSocietyId(user.getId(), societyId).isPresent()) {
            throw new MembershipAlreadyExistsException(
                    "This user already has a membership in this society");
        }

        // 4. Technician ki ACTIVE membership banao (koi flat link nahi)
        Society society = societyRepository.getReferenceById(societyId);

        SocietyMembership membership = new SocietyMembership(
                user, society, MembershipRole.TECHNICIAN, MembershipStatus.ACTIVE);
        membership.setJoinedAt(Instant.now());

        try {
            return MemberResponse.from(membershipRepository.saveAndFlush(membership));
        } catch (DataIntegrityViolationException e) {
            // Do requests ek saath aayi, database ke unique constraint ne doosri ko roka
            throw new MembershipAlreadyExistsException(
                    "This user already has a membership in this society");
        }
    }
}