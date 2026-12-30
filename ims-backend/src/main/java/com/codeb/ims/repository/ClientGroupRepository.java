package com.codeb.ims.repository;
import com.codeb.ims.entity.ClientGroup;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;
import java.util.*;
public interface ClientGroupRepository extends JpaRepository<ClientGroup, String> {
    boolean existsByChain_Id(String id);
    boolean existsByChain_IdAndIdNot(String chainId,String id);
    boolean existsBySubzone_IdAndIdNot(String zoneId,String groupId);
    boolean existsBySubzone_Brand_IdAndIdNot(String brandId,String groupId);
    boolean existsBySubzone_Brand_Chain_IdAndIdNot(String chainId,String groupId);
    boolean existsByNameIgnoreCaseAndIdNot(String name,String id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select g from ClientGroup g where g.id = :id")
    Optional<ClientGroup> findForUpdate(@Param("id") String id);

}
