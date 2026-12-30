package com.codeb.ims.repository;
import com.codeb.ims.entity.Subzone;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;
import java.util.*;
public interface SubzoneRepository extends JpaRepository<Subzone, String> {
    boolean existsByBrand_Id(String id);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select z from Subzone z where z.id = :id")
    Optional<Subzone> findForUpdate(@Param("id") String id);

}
