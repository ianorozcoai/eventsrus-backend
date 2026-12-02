package com.backend.eventsrus.controller;

import com.backend.eventsrus.dto.AdminPlannerListItemResponse;
import com.backend.eventsrus.util.SuspiciousSignup;
import com.backend.eventsrus.service.UserService;
import com.backend.eventsrus.dto.AuthResponse;
import com.backend.eventsrus.enums.Role;
import com.backend.eventsrus.model.User;
import com.backend.eventsrus.repository.UserRepository;
import com.backend.eventsrus.service.AuthService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Real planner directory, protected by SecurityConfig's existing /api/v1/admin/** -> hasRole("ADMIN") rule. */
@Slf4j
@RestController
@RequestMapping("/api/v1/admin/planners")
@RequiredArgsConstructor
public class AdminPlannerController {

    private final UserService userService;
    private final UserRepository userRepository;
    private final AuthService authService;

    @GetMapping
    public List<AdminPlannerListItemResponse> list() {
        return userService.listPlannersForAdmin().stream()
                .map(this::toResponse)
                .toList();
    }

    @GetMapping("/{userId}")
    public AdminPlannerListItemResponse get(@PathVariable Long userId) {
        return toResponse(userService.getPlannerForAdmin(userId));
    }

    /** "View Planner" - same idea as AdminVendorController#impersonate: a normal planner-role token via the real login path. */
    @PostMapping("/{userId}/impersonate")
    public AuthResponse impersonate(@PathVariable Long userId, @RequestParam(required = false) String adminUsername) {
        User planner = userRepository.findById(userId)
                .filter(u -> u.getRole() == Role.PLANNER)
                .orElseThrow(() -> new IllegalStateException("Planner not found: " + userId));
        log.info("Admin '{}' opened planner account for userId={} ({})", adminUsername, userId, planner.getEmail());
        return authService.issueTokenFor(planner);
    }

    private AdminPlannerListItemResponse toResponse(UserService.AdminPlannerListItem item) {
        return AdminPlannerListItemResponse.builder()
                .id(item.id())
                .firstName(item.firstName())
                .lastName(item.lastName())
                .email(item.email())
                .mobileNumber(item.mobileNumber())
                .city(item.city())
                .state(item.state())
                .joinedAt(item.joinedAt())
                .eventsCount(item.eventsCount())
                .signupSource(item.signupSource())
                .lastLoginAt(item.lastLoginAt())
                .suspiciousReasons(SuspiciousSignup.reasons(item.mobileNumber(), item.email()))
                .build();
    }
}
