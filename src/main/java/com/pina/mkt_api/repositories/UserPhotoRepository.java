package com.pina.mkt_api.repositories;

import com.pina.mkt_api.entities.UserPhoto;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface UserPhotoRepository extends JpaRepository<UserPhoto, Long> {

    Optional<UserPhoto> findByUserId(Long userId);

    @Modifying
    @Query("DELETE FROM UserPhoto p WHERE p.user.id = :userId")
    void deleteByUserId(@Param("userId") Long userId);
}
