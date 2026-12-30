package com.codeb.ims.repository;
import com.codeb.ims.entity.Chain;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;
import java.util.*;
public interface ChainRepository extends JpaRepository<Chain, String> {
    boolean existsByGstnNoIgnoreCaseAndIdNot(String gstnNo,String id);
    boolean existsByCustomerGroup_Id(String groupId);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from Chain c where c.id = :id")
    Optional<Chain> findForUpdate(@Param("id") String id);

}
