package com.fixflow.backend.membership;

import com.fixflow.backend.exception.JoinRequestAlreadyDecidedException;
import com.fixflow.backend.exception.JoinRequestNotFoundException;
import com.fixflow.backend.membership.dto.JoinRequestDecisionResponse;
import com.fixflow.backend.membership.dto.ManagerJoinRequestResponse;
import com.fixflow.backend.property.MembershipApartmentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ManagerJoinRequestService {

    private final MembershipApartmentRepository membershipApartmentRepository;
    private final SocietyAccessService societyAccessService;
    private final SocietyMembershipRepository membershipRepository;

    public ManagerJoinRequestService(
            MembershipApartmentRepository membershipApartmentRepository,
            SocietyMembershipRepository membershipRepository,
            SocietyAccessService societyAccessService) {
        this.membershipApartmentRepository = membershipApartmentRepository;
        this.membershipRepository = membershipRepository;
        this.societyAccessService = societyAccessService;
    }
    @Transactional
    public JoinRequestDecisionResponse approve(Long managerUserId, Long societyId, Long membershipId) {

        societyAccessService.requireActiveManager(managerUserId, societyId);

        SocietyMembership membership = loadPendingResident(societyId, membershipId);
        membership.approve();

        return JoinRequestDecisionResponse.from(membership);
    }

    @Transactional
    public JoinRequestDecisionResponse reject(
            Long managerUserId, Long societyId, Long membershipId, String reason) {

        societyAccessService.requireActiveManager(managerUserId, societyId);

        SocietyMembership membership = loadPendingResident(societyId, membershipId);
        membership.reject(reason.trim());

        return JoinRequestDecisionResponse.from(membership);
    }

    private SocietyMembership loadPendingResident(Long societyId, Long membershipId) {

        SocietyMembership membership = membershipRepository
                .findByIdAndSocietyIdForUpdate(membershipId, societyId)
                .orElseThrow(() -> new JoinRequestNotFoundException("Join request not found"));

        // A manager's own membership is not a join request, so it gets the same 404
        if (membership.getRole() != MembershipRole.RESIDENT) {
            throw new JoinRequestNotFoundException("Join request not found");
        }

        if (membership.getStatus() != MembershipStatus.PENDING) {
            throw new JoinRequestAlreadyDecidedException("This join request has already been decided");
        }

        return membership;
    }

    @Transactional(readOnly = true)
    public List<ManagerJoinRequestResponse> list(
            Long managerUserId, Long societyId, MembershipStatus status) {

        societyAccessService.requireActiveManager(managerUserId, societyId);

        return membershipApartmentRepository
                .findOpenLinks(societyId, MembershipRole.RESIDENT, status)
                .stream()
                .map(ManagerJoinRequestResponse::from)
                .toList();
    }


}

