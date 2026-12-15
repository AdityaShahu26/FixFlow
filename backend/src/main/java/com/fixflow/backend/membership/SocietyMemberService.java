package com.fixflow.backend.membership;

import com.fixflow.backend.membership.dto.MemberResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class SocietyMemberService {

    private final SocietyMembershipRepository membershipRepository;
    private final SocietyAccessService societyAccessService;

    public SocietyMemberService(
            SocietyMembershipRepository membershipRepository,
            SocietyAccessService societyAccessService) {
        this.membershipRepository = membershipRepository;
        this.societyAccessService = societyAccessService;
    }

    @Transactional(readOnly = true)
    public List<MemberResponse> list(Long managerUserId, Long societyId) {

        societyAccessService.requireActiveManager(managerUserId, societyId);

        return membershipRepository.findBySocietyIdOrderByUserFullNameAsc(societyId)
                .stream()
                .map(MemberResponse::from)
                .toList();
    }
}