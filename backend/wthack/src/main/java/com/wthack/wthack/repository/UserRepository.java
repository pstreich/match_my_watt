package com.wthack.wthack.repository;

import com.wthack.wthack.model.User;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserRepository extends JpaRepository<User, Long> {

}
