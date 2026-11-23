package com.snapandpack.repository;

import com.snapandpack.model.DeliveryAddress;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Database access for saved delivery locations. */
public interface DeliveryAddressRepository extends JpaRepository<DeliveryAddress, Long> {

    /** One user's saved locations, the default first, then oldest first. */
    List<DeliveryAddress> findByUserIdOrderByDefaultAddressDescIdAsc(Long userId);

    /** Finds a location only if it belongs to this user, so nobody can touch another person's addresses. */
    Optional<DeliveryAddress> findByIdAndUserId(Long id, Long userId);

    /** How many locations a user has saved. */
    long countByUserId(Long userId);

    /** Clears the "default" mark from all of a user's locations, before marking a new one. */
    @Modifying(flushAutomatically = true, clearAutomatically = false)
    @Query("update DeliveryAddress a set a.defaultAddress = false where a.userId = :userId and a.defaultAddress = true")
    int clearDefault(@Param("userId") Long userId);
}
