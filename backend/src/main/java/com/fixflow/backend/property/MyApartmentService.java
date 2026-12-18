package com.fixflow.backend.property;

import com.fixflow.backend.membership.SocietyAccessService;
import com.fixflow.backend.membership.SocietyMembership;
import com.fixflow.backend.property.dto.MyApartmentResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class MyApartmentService {

    private final MembershipApartmentRepository membershipApartmentRepository;
    private final SocietyAccessService societyAccessService;

    public MyApartmentService(
            MembershipApartmentRepository membershipApartmentRepository,
            SocietyAccessService societyAccessService) {
        this.membershipApartmentRepository = membershipApartmentRepository;
        this.societyAccessService = societyAccessService;
    }

    @Transactional(readOnly = true)
    public List<MyApartmentResponse> list(Long userId, Long societyId) {

        // Pehle permission, aur membership server khud nikalta hai, client se nahi leta
        SocietyMembership membership = societyAccessService.requireActiveMember(userId, societyId);

        return membershipApartmentRepository.findOpenLinksWithApartment(membership.getId())
                .stream()
                .map(MyApartmentResponse::from)
                .toList();
    }
}