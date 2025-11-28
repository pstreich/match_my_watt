package com.wthack.wthack.repository;

import com.wthack.wthack.model.ChatMessage;
import com.wthack.wthack.model.SharingGroup;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ChatMessageRepository extends JpaRepository<ChatMessage, Long> {
    
    /**
     * Find all chat messages for a specific sharing group, ordered by timestamp.
     * 
     * @param sharingGroup The sharing group to retrieve messages for
     * @return List of chat messages ordered chronologically
     */
    @Query("SELECT cm FROM ChatMessage cm WHERE cm.sharingGroup = :sharingGroup ORDER BY cm.sentAt ASC")
    List<ChatMessage> findBySharingGroupOrderBySentAtAsc(@Param("sharingGroup") SharingGroup sharingGroup);
}
