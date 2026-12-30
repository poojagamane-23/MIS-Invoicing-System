package com.codeb.ims.repository;
import com.codeb.ims.entity.Brand;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;
import java.util.*;
public interface BrandRepository extends JpaRepository<Brand, String> {
    boolean existsByChain_Id(String id);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select b from Brand b where b.id = :id")
    Optional<Brand> findForUpdate(@Param("id") String id);

}
