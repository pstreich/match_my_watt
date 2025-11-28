package com.wthack.wthack.service;

import com.wthack.wthack.dto.SharingPotential;
import com.wthack.wthack.model.LoadCurve;
import com.wthack.wthack.model.SharingGroup;
import com.wthack.wthack.model.SharingGroupStatus;
import com.wthack.wthack.model.User;
import com.wthack.wthack.repository.SharingGroupRepository;
import com.wthack.wthack.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * Service for managing sharing group proposals, acceptance, and rejection.
 * Handles the lifecycle of energy sharing partnerships between users.
 */
@Service
public class SharingGroupService {

    @Autowired
    private SharingGroupRepository sharingGroupRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private MatchingService matchingService;

    @Autowired
    private CalculationService calculationService;

    /**
     * Propose a sharing group between two users.
     * 
     * Requirements:
     * - Create a sharing group with status PROPOSED
     * - Store projected benefits (shareable kWh, savings for both users) at proposal time
     * - Validate no duplicate proposals exist with same partner
     * - Link both users to the sharing group
     * - Auto-accept if partner has already sent a request (mutual interest)
     * 
     * @param requesterId ID of the user proposing the group
     * @param partnerId ID of the partner user
     * @return Created or auto-accepted SharingGroup
     * @throws IllegalArgumentException if users not found, self-proposal, or duplicate proposal
     */
    @Transactional
    public SharingGroup proposeGroup(Long requesterId, Long partnerId) {
        // Validate users exist
        User requester = userRepository.findById(requesterId)
            .orElseThrow(() -> new IllegalArgumentException("Requester not found: " + requesterId));
        
        User partner = userRepository.findById(partnerId)
            .orElseThrow(() -> new IllegalArgumentException("Partner not found: " + partnerId));

        // Validate not proposing to self
        if (requesterId.equals(partnerId)) {
            throw new IllegalArgumentException("Cannot propose sharing group with yourself");
        }

        // Check if partner has already sent a request to requester (mutual interest)
        Optional<SharingGroup> reverseProposal = sharingGroupRepository.findByUsersAndStatus(
            partner, requester, SharingGroupStatus.PROPOSED
        );

        if (reverseProposal.isPresent()) {
            // Auto-accept the existing proposal (mutual interest = instant match)
            SharingGroup existingGroup = reverseProposal.get();
            existingGroup.setStatus(SharingGroupStatus.MATCHED);
            existingGroup.setMatchedAt(LocalDateTime.now());
            return sharingGroupRepository.save(existingGroup);
        }

        // Check for duplicate PROPOSED sharing group with same partner (same direction)
        Optional<SharingGroup> existingProposal = sharingGroupRepository.findByUsersAndStatus(
            requester, partner, SharingGroupStatus.PROPOSED
        );

        if (existingProposal.isPresent()) {
            throw new IllegalArgumentException(
                "A pending proposal already exists between these users"
            );
        }

        // Calculate sharing potential and projected benefits
        SharingPotential potential = matchingService.calculateSharingPotential(requester, partner);
        
        // Calculate potential load curves for both users
        List<LoadCurve> requesterPotentialCurve = calculatePotentialCurveForUser(
            requester, partner, potential.getSharedLoadCurves()
        );
        List<LoadCurve> partnerPotentialCurve = calculatePotentialCurveForUser(
            partner, requester, potential.getSharedLoadCurves()
        );

        // Calculate cost savings for both users using their custom prices
        double requesterSavings = calculationService.calculateCostSavings(
            requester.getNetLoadCurves(), 
            requesterPotentialCurve,
            requester.getBuyingPricePerKwh(),
            requester.getSellingPricePerKwh()
        );
        double partnerSavings = calculationService.calculateCostSavings(
            partner.getNetLoadCurves(), 
            partnerPotentialCurve,
            partner.getBuyingPricePerKwh(),
            partner.getSellingPricePerKwh()
        );

        // Create sharing group with PROPOSED status
        SharingGroup sharingGroup = new SharingGroup(requester, partner);
        sharingGroup.setStatus(SharingGroupStatus.PROPOSED);
        sharingGroup.setCreatedAt(LocalDateTime.now());
        
        // Store projected benefits
        sharingGroup.setProjectedShareableKwh(potential.getTotalShareableKwh());
        sharingGroup.setProjectedSavingsUser1(requesterSavings);
        sharingGroup.setProjectedSavingsUser2(partnerSavings);

        // Save and return
        return sharingGroupRepository.save(sharingGroup);
    }

    /**
     * Accept a sharing group proposal.
     * 
     * Requirements:
     * - Change status to MATCHED
     * - Set matchedAt timestamp
     * - Validate that the user is part of the group
     * - Validate that the group is in PROPOSED status
     * 
     * @param groupId ID of the sharing group
     * @param userId ID of the user accepting the proposal
     * @return Updated SharingGroup
     * @throws IllegalArgumentException if group not found, user not part of group, or invalid status
     */
    @Transactional
    public SharingGroup acceptProposal(Long groupId, Long userId) {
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
                "Can only accept proposals with PROPOSED status. Current status: " + sharingGroup.getStatus()
            );
        }

        // Update status to MATCHED and set matchedAt timestamp
        sharingGroup.setStatus(SharingGroupStatus.MATCHED);
        sharingGroup.setMatchedAt(LocalDateTime.now());

        // Save and return
        return sharingGroupRepository.save(sharingGroup);
    }

    /**
     * Reject a sharing group proposal.
     * 
     * Requirements:
     * - Mark status as REJECTED
     * - Remove the record from the database
     * - Validate that the user is part of the group
     * - Validate that the group is in PROPOSED status
     * 
     * @param groupId ID of the sharing group
     * @param userId ID of the user rejecting the proposal
     * @throws IllegalArgumentException if group not found, user not part of group, or invalid status
     */
    @Transactional
    public void rejectProposal(Long groupId, Long userId) {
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

        // Mark as REJECTED and remove the record
        sharingGroup.setStatus(SharingGroupStatus.REJECTED);
        sharingGroupRepository.delete(sharingGroup);
    }

    /**
     * Retrieve all matched connections for a user.
     * 
     * Requirements:
     * - Retrieve all MATCHED groups for a user
     * - Return partner information and projected benefits
     * 
     * @param userId ID of the user
     * @return List of SharingGroups with MATCHED status
     * @throws IllegalArgumentException if user not found
     */
    public List<SharingGroup> getMatchedConnections(Long userId) {
        // Validate user exists
        User user = userRepository.findById(userId)
            .orElseThrow(() -> new IllegalArgumentException("User not found: " + userId));

        // Get all sharing groups for this user
        List<SharingGroup> allGroups = sharingGroupRepository.findByUser(user);

        // Filter to only MATCHED groups
        return allGroups.stream()
            .filter(group -> group.getStatus() == SharingGroupStatus.MATCHED)
            .toList();
    }

    /**
     * Retrieve all pending requests for a user.
     * 
     * Requirements:
     * - Retrieve all PROPOSED groups for a user
     * - Return partner information and projected benefits
     * 
     * @param userId ID of the user
     * @return List of SharingGroups with PROPOSED status
     * @throws IllegalArgumentException if user not found
     */
    public List<SharingGroup> getPendingRequests(Long userId) {
        // Validate user exists
        User user = userRepository.findById(userId)
            .orElseThrow(() -> new IllegalArgumentException("User not found: " + userId));

        // Get all sharing groups for this user
        List<SharingGroup> allGroups = sharingGroupRepository.findByUser(user);

        // Filter to only PROPOSED groups
        return allGroups.stream()
            .filter(group -> group.getStatus() == SharingGroupStatus.PROPOSED)
            .toList();
    }

    /**
     * Calculate potential load curve for a user after sharing.
     * Determines if the user is primarily a surplus or deficit user.
     * 
     * @param user User to calculate potential curve for
     * @param partner Partner user
     * @param sharedEnergy Shared energy load curves
     * @return Potential load curve after sharing
     */
    private List<LoadCurve> calculatePotentialCurveForUser(User user, User partner, 
                                                            List<LoadCurve> sharedEnergy) {
        // Determine if user is primarily surplus (producer) or deficit (consumer)
        // by checking the average net energy
        double avgNetEnergy = user.getNetLoadCurves().stream()
            .mapToDouble(LoadCurve::getValue)
            .average()
            .orElse(0.0);

        boolean isSurplusUser = avgNetEnergy < 0;

        return calculationService.calculatePotentialLoadCurve(
            user.getNetLoadCurves(),
            sharedEnergy,
            isSurplusUser
        );
    }
}
