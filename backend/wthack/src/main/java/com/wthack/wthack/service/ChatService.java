package com.wthack.wthack.service;

import com.wthack.wthack.model.ChatMessage;
import com.wthack.wthack.model.SharingGroup;
import com.wthack.wthack.model.SharingGroupStatus;
import com.wthack.wthack.model.User;
import com.wthack.wthack.repository.ChatMessageRepository;
import com.wthack.wthack.repository.SharingGroupRepository;
import com.wthack.wthack.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Service for managing chat functionality for proposed sharing groups.
 * Handles message sending, retrieval, and rejection from chat interface.
 */
@Service
public class ChatService {

    @Autowired
    private ChatMessageRepository chatMessageRepository;

    @Autowired
    private SharingGroupRepository sharingGroupRepository;

    @Autowired
    private UserRepository userRepository;

    /**
     * Send a chat message to a sharing group.
     * 
     * Requirements:
     * - Create and store chat messages with timestamp and sender information
     * - Validate that chat is only enabled for PROPOSED groups
     * - Validate that sender is part of the sharing group
     * 
     * @param groupId ID of the sharing group
     * @param senderId ID of the user sending the message
     * @param messageText Text content of the message
     * @return Created ChatMessage
     * @throws IllegalArgumentException if group not found, invalid status, or sender not part of group
     */
    @Transactional
    public ChatMessage sendMessage(Long groupId, Long senderId, String messageText) {
        // Validate sharing group exists
        SharingGroup sharingGroup = sharingGroupRepository.findById(groupId)
            .orElseThrow(() -> new IllegalArgumentException("Sharing group not found: " + groupId));

        // Validate that chat is only enabled for PROPOSED groups
        if (sharingGroup.getStatus() != SharingGroupStatus.PROPOSED) {
            throw new IllegalArgumentException(
                "Chat is only enabled for PROPOSED groups. Current status: " + sharingGroup.getStatus()
            );
        }

        // Validate sender exists
        User sender = userRepository.findById(senderId)
            .orElseThrow(() -> new IllegalArgumentException("Sender not found: " + senderId));

        // Validate sender is part of the sharing group
        if (!sharingGroup.getUser1().getId().equals(senderId) && 
            !sharingGroup.getUser2().getId().equals(senderId)) {
            throw new IllegalArgumentException("Sender is not part of this sharing group");
        }

        // Validate message text is not empty
        if (messageText == null || messageText.trim().isEmpty()) {
            throw new IllegalArgumentException("Message text cannot be empty");
        }

        // Create and save chat message
        ChatMessage chatMessage = new ChatMessage(sharingGroup, sender, messageText);
        chatMessage.setSentAt(LocalDateTime.now());
        chatMessage.setRead(false);

        return chatMessageRepository.save(chatMessage);
    }

    /**
     * Retrieve all messages for a sharing group.
     * 
     * Requirements:
     * - Retrieve messages for a sharing group
     * - Return messages in chronological order
     * - Validate that requester is part of the sharing group
     * 
     * @param groupId ID of the sharing group
     * @param requesterId ID of the user requesting messages
     * @return List of ChatMessages ordered chronologically
     * @throws IllegalArgumentException if group not found or requester not part of group
     */
    public List<ChatMessage> getMessages(Long groupId, Long requesterId) {
        // Validate sharing group exists
        SharingGroup sharingGroup = sharingGroupRepository.findById(groupId)
            .orElseThrow(() -> new IllegalArgumentException("Sharing group not found: " + groupId));

        // Validate requester is part of the sharing group
        if (!sharingGroup.getUser1().getId().equals(requesterId) && 
            !sharingGroup.getUser2().getId().equals(requesterId)) {
            throw new IllegalArgumentException("User is not part of this sharing group");
        }

        // Retrieve and return messages ordered by timestamp
        return chatMessageRepository.findBySharingGroupOrderBySentAtAsc(sharingGroup);
    }

    /**
     * Reject a sharing group proposal from the chat interface.
     * 
     * Requirements:
     * - Update sharing group status to REJECTED
     * - Disable further messaging
     * - Remove the sharing group record
     * - Preserve chat history for record-keeping
     * - Validate that user is part of the group
     * - Validate that group is in PROPOSED status
     * 
     * @param groupId ID of the sharing group
     * @param userId ID of the user rejecting the proposal
     * @throws IllegalArgumentException if group not found, user not part of group, or invalid status
     */
    @Transactional
    public void rejectFromChat(Long groupId, Long userId) {
        // Validate sharing group exists
        SharingGroup sharingGroup = sharingGroupRepository.findById(groupId)
            .orElseThrow(() -> new IllegalArgumentException("Sharing group not found: " + groupId));

        // Validate user is part of the sharing group
        if (!sharingGroup.getUser1().getId().equals(userId) && 
            !sharingGroup.getUser2().getId().equals(userId)) {
            throw new IllegalArgumentException("User is not part of this sharing group");
        }

        // Validate group is in PROPOSED status
        if (sharingGroup.getStatus() != SharingGroupStatus.PROPOSED) {
            throw new IllegalArgumentException(
                "Can only reject proposals with PROPOSED status. Current status: " + sharingGroup.getStatus()
            );
        }

        // Update status to REJECTED
        sharingGroup.setStatus(SharingGroupStatus.REJECTED);
        
        // Note: Chat messages are preserved because they have a foreign key to the sharing group
        // and we're not cascading deletes. The messages remain in the database for record-keeping.
        
        // Remove the sharing group record
        sharingGroupRepository.delete(sharingGroup);
    }
}
