package com.pulse.service;

import com.pulse.entity.Group;
import com.pulse.entity.Message;
import com.pulse.entity.User;
import com.pulse.repository.GroupRepository;
import com.pulse.repository.MessageRepository;
import com.pulse.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

/**
 * Once a day: wipes the public demo group's messages back to the seeded conversation
 * and deletes any other groups the demo accounts created, so anything a visitor
 * posts or creates is gone within 24 hours.
 * Runs once a day, so it wakes the database for a few minutes at most.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DemoResetService {

    // Mirrors CONVERSATION in scripts/seed-demo-data.mjs.
    static final List<String[]> SEED_CONVERSATION = List.of(
            new String[]{"alice", "Hey team, pushed the deploy config fixes"},
            new String[]{"bob", "Nice, pulling now"},
            new String[]{"carol", "Real-time messages are working on my end"},
            new String[]{"alice", "STOMP handshake looking solid"},
            new String[]{"bob", "This is the feature I'm most proud of tbh"}
    );

    // Seeded accounts visitors can use (demo button, or the published seed passwords).
    static final List<String> DEMO_ACCOUNTS = List.of("alice", "bob", "carol");

    private final GroupRepository groupRepository;
    private final MessageRepository messageRepository;
    private final UserRepository userRepository;

    @Value("${demo.group-id:#{null}}")
    private Long demoGroupId;

    @Scheduled(cron = "${demo.reset-cron:0 0 8 * * *}", zone = "UTC")
    @Transactional
    public void resetDemoGroup() {
        if (demoGroupId == null) {
            return;
        }

        Optional<Group> group = groupRepository.findById(demoGroupId);
        if (group.isEmpty()) {
            log.warn("Demo group {} not found, skipping reset", demoGroupId);
            return;
        }

        int deleted = messageRepository.deleteByGroupId(demoGroupId);

        int groupsRemoved = 0;
        for (String username : DEMO_ACCOUNTS) {
            Optional<User> account = userRepository.findByUsername(username);
            if (account.isEmpty()) {
                continue;
            }
            List<Group> extraGroups = groupRepository.findByCreatedBy(account.get().getId()).stream()
                    .filter(g -> !g.getId().equals(demoGroupId))
                    .toList();
            groupRepository.deleteAll(extraGroups);
            groupsRemoved += extraGroups.size();
        }

        int restored = 0;
        for (String[] line : SEED_CONVERSATION) {
            Optional<User> sender = userRepository.findByUsername(line[0]);
            if (sender.isEmpty()) {
                continue;
            }
            messageRepository.save(Message.builder()
                    .group(group.get())
                    .sender(sender.get())
                    .content(line[1])
                    .build());
            restored++;
        }

        log.info("Reset demo group {}: deleted {} messages, restored {}, removed {} visitor-created groups",
                demoGroupId, deleted, restored, groupsRemoved);
    }
}
