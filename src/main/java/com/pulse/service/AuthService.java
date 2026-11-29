package com.pulse.service;

import com.pulse.dto.AuthResponse;
import com.pulse.dto.LoginRequest;
import com.pulse.dto.RegisterRequest;
import com.pulse.dto.UserResponse;
import com.pulse.entity.AuditLogEventType;
import com.pulse.entity.GroupMember;
import com.pulse.entity.User;
import com.pulse.repository.GroupMemberRepository;
import com.pulse.repository.GroupRepository;
import com.pulse.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AuditLogService auditLogService;
    private final GroupRepository groupRepository;
    private final GroupMemberRepository groupMemberRepository;

    // Group every new user joins on sign-up, so the deployed demo isn't empty. Unset = off.
    @Value("${demo.group-id:#{null}}")
    private Long demoGroupId;

    // Seeded accounts the "Try demo" button can sign in as, first one is the default. Empty = off.
    // Keep these to plain members: the group owner could remove everyone else from the demo.
    @Value("${demo.users:bob,carol}")
    private String demoUsers;

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        if (userRepository.existsByUsername(request.getUsername())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Username already taken");
        }

        if (userRepository.existsByEmail(request.getEmail())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Email already registered");
        }

        User user = User.builder()
                .username(request.getUsername())
                .email(request.getEmail())
                .password(passwordEncoder.encode(request.getPassword()))
                .displayName(request.getDisplayName())
                .status(User.UserStatus.ONLINE)
                .lastSeenAt(LocalDateTime.now())
                .build();

        User savedUser = userRepository.save(user);
        auditLogService.record(
            AuditLogEventType.USER_REGISTERED,
            savedUser.getId(),
            savedUser.getUsername(),
            "USER",
            savedUser.getId(),
            savedUser.getUsername(),
            "User registered"
        );
        joinDemoGroup(savedUser);
        String token = jwtService.generateToken(savedUser.getId(), savedUser.getUsername());

        return new AuthResponse(
                token,
                savedUser.getId(),
                savedUser.getUsername(),
                savedUser.getEmail(),
                savedUser.getDisplayName()
        );
    }

    @Transactional
    public AuthResponse login(LoginRequest request) {
        User user = userRepository.findByUsername(request.getUsernameOrEmail())
                .or(() -> userRepository.findByEmail(request.getUsernameOrEmail()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid credentials"));

        if (!passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            auditLogService.recordIndependent(
                    AuditLogEventType.USER_LOGIN_FAILED,
                    null,
                    request.getUsernameOrEmail(),
                    "USER",
                    null,
                    request.getUsernameOrEmail(),
                    "Invalid credentials"
            );
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid credentials");
        }

        return completeLogin(user, "User logged in");
    }

    // Signs in as a seeded demo account without a password, so visitors can try the app in one click.
    @Transactional
    public AuthResponse demoLogin(String requestedUsername) {
        List<String> allowed = demoUsernames();
        if (allowed.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Demo login is disabled");
        }

        String username = (requestedUsername == null || requestedUsername.isBlank())
                ? allowed.get(0)
                : requestedUsername.trim();
        if (!allowed.contains(username)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Not a demo account");
        }

        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Demo account not set up"));

        // A previous visitor may have left the demo group as this user; put them back.
        if (demoGroupId != null && !groupMemberRepository.existsByGroupIdAndUserId(demoGroupId, user.getId())) {
            joinDemoGroup(user);
        }

        return completeLogin(user, "Demo login");
    }

    public List<String> demoUsernames() {
        if (demoUsers == null) {
            return List.of();
        }
        return Arrays.stream(demoUsers.split(","))
                .map(String::trim)
                .filter(name -> !name.isEmpty())
                .toList();
    }

    private AuthResponse completeLogin(User user, String auditMessage) {
        user.setLastSeenAt(LocalDateTime.now());
        user.setStatus(User.UserStatus.ONLINE);
        userRepository.save(user);
        auditLogService.record(
            AuditLogEventType.USER_LOGIN_SUCCESS,
            user.getId(),
            user.getUsername(),
            "USER",
            user.getId(),
            user.getUsername(),
            auditMessage
        );

        String token = jwtService.generateToken(user.getId(), user.getUsername());

        return new AuthResponse(
                token,
                user.getId(),
                user.getUsername(),
                user.getEmail(),
                user.getDisplayName()
        );
    }

    private void joinDemoGroup(User user) {
        if (demoGroupId == null) {
            return;
        }

        groupRepository.findById(demoGroupId).ifPresentOrElse(group -> {
            groupMemberRepository.save(GroupMember.builder()
                    .group(group)
                    .user(user)
                    .role(GroupMember.MemberRole.MEMBER)
                    .build());
            auditLogService.record(
                AuditLogEventType.GROUP_MEMBER_ADDED,
                user.getId(),
                user.getUsername(),
                "GROUP",
                group.getId(),
                group.getName(),
                "User auto-joined demo group"
            );
        }, () -> log.warn("Demo group {} not found, skipping auto-join for user {}", demoGroupId, user.getId()));
    }

    public UserResponse getCurrentUser(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));

        return UserResponse.from(user);
    }
}
