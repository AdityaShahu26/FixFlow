package com.fixflow.backend.membership;

import com.fixflow.backend.membership.dto.ManagerJoinRequestResponse;
import com.fixflow.backend.property.MembershipApartmentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ManagerJoinRequestService {

    private final MembershipApartmentRepository membershipApartmentRepository;
    private final SocietyAccessService societyAccessService;

    public ManagerJoinRequestService(
            MembershipApartmentRepository membershipApartmentRepository,
            SocietyAccessService societyAccessService) {
        this.membershipApartmentRepository = membershipApartmentRepository;
        this.societyAccessService = societyAccessService;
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

