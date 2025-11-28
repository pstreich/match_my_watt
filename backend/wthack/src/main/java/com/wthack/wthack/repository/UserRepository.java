package com.wthack.wthack.repository;

import com.wthack.wthack.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface UserRepository extends JpaRepository<User, Long> {
    
    /**
     * Find all users in a specific district.
     * 
     * @param district The district to search in
     * @return List of users in the district
     */
    List<User> findByDistrict(String district);
}
