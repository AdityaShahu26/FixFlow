package com.fixflow.backend.membership;

import com.fixflow.backend.building.Building;
import com.fixflow.backend.building.BuildingRepository;
import com.fixflow.backend.exception.ApartmentNotFoundException;
import com.fixflow.backend.exception.MembershipAlreadyExistsException;
import com.fixflow.backend.exception.SocietyNotFoundException;
import com.fixflow.backend.membership.dto.CreateJoinRequest;
import com.fixflow.backend.membership.dto.JoinRequestResponse;
import com.fixflow.backend.property.Apartment;
import com.fixflow.backend.property.ApartmentRepository;
import com.fixflow.backend.property.MembershipApartment;
import com.fixflow.backend.property.MembershipApartmentRepository;
import com.fixflow.backend.society.Society;
import com.fixflow.backend.society.SocietyRepository;
import com.fixflow.backend.user.UserRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

@Service
public class JoinRequestService {

    private final SocietyRepository societyRepository;
    private final BuildingRepository buildingRepository;
    private final ApartmentRepository apartmentRepository;
    private final SocietyMembershipRepository membershipRepository;
    private final MembershipApartmentRepository membershipApartmentRepository;
    private final UserRepository userRepository;

    public JoinRequestService(
            SocietyRepository societyRepository,
            BuildingRepository buildingRepository,
            ApartmentRepository apartmentRepository,
            SocietyMembershipRepository membershipRepository,
            MembershipApartmentRepository membershipApartmentRepository,
            UserRepository userRepository) {
        this.societyRepository = societyRepository;
        this.buildingRepository = buildingRepository;
        this.apartmentRepository = apartmentRepository;
        this.membershipRepository = membershipRepository;
        this.membershipApartmentRepository = membershipApartmentRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public JoinRequestResponse create(Long userId, Long societyId, CreateJoinRequest request) {

        // 1. The society must exist
        Society society = societyRepository.findById(societyId)
                .orElseThrow(() -> new SocietyNotFoundException("Society not found"));

        // 2. The flat must exist in THIS society. One message covers both "no such building"
        //    and "no such flat", so a caller can't tell which part was wrong.
        String buildingName = request.buildingName().trim();
        String flatNumber = request.flatNumber().trim();

        Building building = buildingRepository.findBySocietyIdAndName(societyId, buildingName)
                .orElseThrow(() -> new ApartmentNotFoundException("Apartment not found"));

        Apartment apartment = apartmentRepository
                .findByBuildingIdAndFlatNumber(building.getId(), flatNumber)
                .orElseThrow(() -> new ApartmentNotFoundException("Apartment not found"));

        // 3. Decide what to do with any existing membership
        Optional<SocietyMembership> existing =
                membershipRepository.findByUserIdAndSocietyId(userId, societyId);

        SocietyMembership membership;

        if (existing.isEmpty()) {
            membership = createPendingMembership(userId, society);
        } else {
            membership = existing.get();

            switch (membership.getStatus()) {
                case ACTIVE, PENDING -> throw new MembershipAlreadyExistsException(
                        "You already have a membership or a pending request for this society");
                case SUSPENDED -> throw new MembershipAlreadyExistsException(
                        "Your membership is suspended. Please contact your society manager");
                case REJECTED -> membership = reopenRejectedMembership(membership);
            }
        }

        // 4. Link the membership to the flat
        MembershipApartment link = new MembershipApartment(
                membership, apartment, request.relationship(), Instant.now());
        membershipApartmentRepository.saveAndFlush(link);

        return new JoinRequestResponse(
                membership.getId(),
                societyId,
                building.getName(),
                apartment.getFlatNumber(),
                request.relationship(),
                membership.getStatus(),
                membership.getUpdatedAt()
        );
    }

    private SocietyMembership createPendingMembership(Long userId, Society society) {
        try {
            return membershipRepository.saveAndFlush(new SocietyMembership(
                    userRepository.getReferenceById(userId),
                    society,
                    MembershipRole.RESIDENT,
                    MembershipStatus.PENDING));
        } catch (DataIntegrityViolationException e) {
            // Two simultaneous requests: the unique (user_id, society_id) constraint caught the loser
            throw new MembershipAlreadyExistsException(
                    "You already have a membership or a pending request for this society");
        }
    }

    private SocietyMembership reopenRejectedMembership(SocietyMembership membership) {

        // End any links left over from the earlier request, and flush BEFORE adding the new
        // link. Hibernate runs inserts before updates in one flush, so without this the new
        // link could hit the "one active link per flat" index while the old one is still open.
        List<MembershipApartment> staleLinks =
                membershipApartmentRepository.findByMembershipIdAndValidUntilIsNull(membership.getId());
        Instant now = Instant.now();
        staleLinks.forEach(link -> link.setValidUntil(now));
        membershipApartmentRepository.saveAllAndFlush(staleLinks);

        membership.setRole(MembershipRole.RESIDENT);
        membership.setStatus(MembershipStatus.PENDING);
        membership.setRejectionReason(null);
        return membershipRepository.saveAndFlush(membership);
    }
}