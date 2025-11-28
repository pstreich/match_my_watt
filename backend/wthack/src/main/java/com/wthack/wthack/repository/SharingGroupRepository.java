package com.wthack.wthack.repository;

import com.wthack.wthack.model.SharingGroup;
import com.wthack.wthack.model.SharingGroupStatus;
import com.wthack.wthack.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface SharingGroupRepository extends JpaRepository<SharingGroup, Long> {
    
    /**
     * Find all sharing groups for a specific user (either as user1 or user2).
     * 
     * @param user The user to search for
     * @return List of sharing groups involving the user
     */
    @Query("SELECT sg FROM SharingGroup sg WHERE sg.user1 = :user OR sg.user2 = :user")
    List<SharingGroup> findByUser(@Param("user") User user);
    
    /**
     * Find sharing groups by status.
     * 
     * @param status The status to filter by
     * @return List of sharing groups with the specified status
     */
    List<SharingGroup> findByStatus(SharingGroupStatus status);
    
    /**
     * Find a sharing group between two specific users with a specific status.
     * 
     * @param user1 First user
     * @param user2 Second user
     * @param status Status to filter by
     * @return Optional containing the sharing group if found
     */
    @Query("SELECT sg FROM SharingGroup sg WHERE " +
           "((sg.user1 = :user1 AND sg.user2 = :user2) OR (sg.user1 = :user2 AND sg.user2 = :user1)) " +
           "AND sg.status = :status")
    Optional<SharingGroup> findByUsersAndStatus(@Param("user1") User user1, 
                                                  @Param("user2") User user2, 
                                                  @Param("status") SharingGroupStatus status);
    
    /**
     * Find all sharing groups between two specific users regardless of status.
     * 
     * @param user1 First user
     * @param user2 Second user
     * @return List of sharing groups between the two users
     */
    @Query("SELECT sg FROM SharingGroup sg WHERE " +
           "(sg.user1 = :user1 AND sg.user2 = :user2) OR (sg.user1 = :user2 AND sg.user2 = :user1)")
    List<SharingGroup> findByUsers(@Param("user1") User user1, @Param("user2") User user2);
}
