package com.codeb.ims.repository;
import com.codeb.ims.entity.Estimate;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;
import java.util.*;
public interface EstimateRepository extends JpaRepository<Estimate, String> {
    boolean existsByChain_Id(String id);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select e from Estimate e where e.id = :id")
    Optional<Estimate> findLocked(@Param("id") String id);
}
