package com.wthack.wthack.service;

import com.wthack.wthack.dto.PartnerMatch;
import com.wthack.wthack.dto.SharingPotential;
import com.wthack.wthack.model.LoadCurve;
import com.wthack.wthack.model.User;
import com.wthack.wthack.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Service for matching users with potential energy sharing partners.
 * Implements partner search, compatibility calculation, and ranking logic.
 */
@Service
public class MatchingService {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private CalculationService calculationService;

    @Autowired
    private com.wthack.wthack.repository.SharingGroupRepository sharingGroupRepository;

    /**
     * Find potential sharing partners for a user.
     * 
     * Algorithm:
     * 1. Search users in the same district
     * 2. Exclude the requesting user
     * 3. Filter users with complementary energy patterns
     * 4. Calculate sharing potential for each match
     * 5. Rank by shareable energy
     * 
     * @param userId ID of the user requesting partners
     * @return List of PartnerMatch DTOs ranked by sharing potential
     */
    public List<PartnerMatch> findPotentialPartners(Long userId) {
        // Get the requesting user
        User requester = userRepository.findById(userId)
            .orElseThrow(() -> new IllegalArgumentException("User not found: " + userId));

        // Check if requester has load curve data
        if (requester.getNetLoadCurves() == null || requester.getNetLoadCurves().isEmpty()) {
            return new ArrayList<>();
        }

        // Find all users in the same district
        List<User> usersInDistrict = userRepository.findByDistrict(requester.getDistrict());

        // Filter and calculate matches
        List<PartnerMatch> matches = new ArrayList<>();
        for (User potentialPartner : usersInDistrict) {
            // Exclude the requesting user
            if (potentialPartner.getId().equals(userId)) {
                continue;
            }

            // Skip users without load curve data
            if (potentialPartner.getNetLoadCurves() == null || potentialPartner.getNetLoadCurves().isEmpty()) {
                continue;
            }

            // Check for complementary patterns and calculate sharing potential
            SharingPotential potential = calculateSharingPotential(requester, potentialPartner);

            // Only include partners with actual sharing potential (complementary patterns)
            if (potential.getTotalShareableKwh() > 0) {
                // Calculate potential load curves for both users
                List<LoadCurve> requesterPotentialCurve = calculatePotentialCurveForUser(
                    requester, potentialPartner, potential.getSharedLoadCurves(), true
                );
                List<LoadCurve> partnerPotentialCurve = calculatePotentialCurveForUser(
                    potentialPartner, requester, potential.getSharedLoadCurves(), false
                );

                // Calculate cost savings for both users using their custom prices
                double requesterSavings = calculationService.calculateCostSavings(
                    requester.getNetLoadCurves(), 
                    requesterPotentialCurve,
                    requester.getBuyingPricePerKwh(),
                    requester.getSellingPricePerKwh()
                );
                double partnerSavings = calculationService.calculateCostSavings(
                    potentialPartner.getNetLoadCurves(), 
                    partnerPotentialCurve,
                    potentialPartner.getBuyingPricePerKwh(),
                    potentialPartner.getSellingPricePerKwh()
                );

                // Create PartnerMatch DTO
                PartnerMatch match = new PartnerMatch(
                    potentialPartner,
                    potential.getTotalShareableKwh(),
                    requesterSavings,
                    partnerSavings,
                    requesterPotentialCurve,
                    partnerPotentialCurve
                );

                // Check if this partner has already sent a request to the requester
                boolean hasPendingRequest = sharingGroupRepository.findByUsersAndStatus(
                    potentialPartner, requester, com.wthack.wthack.model.SharingGroupStatus.PROPOSED
                ).isPresent();
                match.setHasPendingRequest(hasPendingRequest);

                // Calculate directional energy flow
                double[] energyFlow = calculationService.calculateDirectionalEnergyFlow(
                    requester.getNetLoadCurves(), potentialPartner.getNetLoadCurves()
                );
                match.setEnergyReceivedFromPartner(energyFlow[0]); // Energy requester receives from partner
                match.setEnergySoldToPartner(energyFlow[1]); // Energy requester sells to partner

                // Calculate Green Coins if requester is PRIVATE and partner is COMPANY
                if (requester.getUserType() == com.wthack.wthack.model.UserType.PRIVATE && 
                    potentialPartner.getUserType() == com.wthack.wthack.model.UserType.COMPANY) {
                    
                    Double greenCoinRate = potentialPartner.getGreenCoinRatePerKwh();
                    if (greenCoinRate != null && greenCoinRate > 0) {
                        // Calculate Green Coins: shareableEnergyKwh × company.greenCoinRatePerKwh
                        double greenCoinsEarned = potential.getTotalShareableKwh() * greenCoinRate;
                        
                        match.setGreenCoinsEarned(greenCoinsEarned);
                        match.setGreenCoinRate(greenCoinRate);
                        match.setGreenCoinPromotionalText(potentialPartner.getGreenCoinPromotionalText());
                    }
                }

                matches.add(match);
            }
        }

        // Rank partners by sharing potential
        return rankPartners(matches);
    }

    /**
     * Calculate sharing potential between two users.
     * 
     * @param user1 First user
     * @param user2 Second user
     * @return SharingPotential with total shareable kWh and shared load curves
     */
    public SharingPotential calculateSharingPotential(User user1, User user2) {
        // Calculate shared energy at each timestamp
        List<LoadCurve> sharedLoadCurves = calculationService.calculateSharedEnergy(
            user1.getNetLoadCurves(),
            user2.getNetLoadCurves()
        );

        // Sum total shareable energy
        double totalShareableKwh = sharedLoadCurves.stream()
            .mapToDouble(LoadCurve::getValue)
            .sum();

        return new SharingPotential(totalShareableKwh, sharedLoadCurves);
    }

    /**
     * Rank partners by sharing potential in descending order.
     * 
     * @param matches List of partner matches to rank
     * @return Sorted list with highest sharing potential first
     */
    public List<PartnerMatch> rankPartners(List<PartnerMatch> matches) {
        return matches.stream()
            .sorted(Comparator.comparingDouble(PartnerMatch::getShareableEnergyKwh).reversed())
            .collect(Collectors.toList());
    }

    /**
     * Calculate potential load curve for a user after sharing.
     * Determines if the user is primarily a surplus or deficit user.
     * 
     * @param user User to calculate potential curve for
     * @param partner Partner user
     * @param sharedEnergy Shared energy load curves
     * @param isRequester True if this is the requesting user
     * @return Potential load curve after sharing
     */
    private List<LoadCurve> calculatePotentialCurveForUser(User user, User partner, 
                                                            List<LoadCurve> sharedEnergy, 
                                                            boolean isRequester) {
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
