package com.pulse.service;

import com.pulse.entity.Group;
import com.pulse.entity.Message;
import com.pulse.entity.User;
import com.pulse.repository.GroupRepository;
import com.pulse.repository.MessageRepository;
import com.pulse.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DemoResetServiceTest {

    @Mock
    private GroupRepository groupRepository;

    @Mock
    private MessageRepository messageRepository;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private DemoResetService demoResetService;

    @Test
    void reset_doesNothingWhenNoDemoGroupConfigured() {
        demoResetService.resetDemoGroup();

        verify(messageRepository, never()).deleteByGroupId(anyLong());
    }

    @Test
    void reset_deletesMessagesAndRestoresSeedConversation() {
        ReflectionTestUtils.setField(demoResetService, "demoGroupId", 7L);
        Group group = Group.builder().id(7L).name("Product Team").build();
        when(groupRepository.findById(7L)).thenReturn(Optional.of(group));
        when(userRepository.findByUsername(anyString()))
                .thenAnswer(inv -> Optional.of(User.builder().username(inv.getArgument(0)).build()));

        demoResetService.resetDemoGroup();

        verify(messageRepository).deleteByGroupId(7L);
        ArgumentCaptor<Message> saved = ArgumentCaptor.forClass(Message.class);
        verify(messageRepository, times(DemoResetService.SEED_CONVERSATION.size())).save(saved.capture());
        assertEquals("alice", saved.getAllValues().get(0).getSender().getUsername());
        assertEquals(group, saved.getAllValues().get(0).getGroup());
    }

    @Test
    void reset_deletesGroupsDemoAccountsCreatedButKeepsTheDemoGroup() {
        ReflectionTestUtils.setField(demoResetService, "demoGroupId", 7L);
        Group demoGroup = Group.builder().id(7L).build();
        Group junk = Group.builder().id(9L).build();
        when(groupRepository.findById(7L)).thenReturn(Optional.of(demoGroup));
        when(userRepository.findByUsername(anyString()))
                .thenAnswer(inv -> Optional.of(User.builder().id(1L).username(inv.getArgument(0)).build()));
        when(groupRepository.findByCreatedBy(1L)).thenReturn(List.of(demoGroup, junk));

        demoResetService.resetDemoGroup();

        verify(groupRepository, times(DemoResetService.DEMO_ACCOUNTS.size())).deleteAll(List.of(junk));
    }

    @Test
    void reset_skipsLinesWhoseSenderIsMissing() {
        ReflectionTestUtils.setField(demoResetService, "demoGroupId", 7L);
        when(groupRepository.findById(7L)).thenReturn(Optional.of(Group.builder().id(7L).build()));
        when(userRepository.findByUsername(anyString())).thenReturn(Optional.empty());

        demoResetService.resetDemoGroup();

        verify(messageRepository).deleteByGroupId(7L);
        verify(messageRepository, never()).save(any());
    }

    @Test
    void reset_skipsWhenDemoGroupMissing() {
        ReflectionTestUtils.setField(demoResetService, "demoGroupId", 7L);
        when(groupRepository.findById(7L)).thenReturn(Optional.empty());

        demoResetService.resetDemoGroup();

        verify(messageRepository, never()).deleteByGroupId(anyLong());
    }
}
