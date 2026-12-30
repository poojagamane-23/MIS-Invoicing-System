package com.codeb.ims.repository;
import com.codeb.ims.entity.Client;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;
import java.util.*;
public interface ClientRepository extends JpaRepository<Client, String> {
    boolean existsByClientChain_Id(String id);
    boolean existsByClientChain_IdAndClientGroup_IdNot(String chainId,String groupId);
    boolean existsByClientGroup_Id(String groupId);
    boolean existsByClientBrand_Id(String brandId);
    boolean existsByClientBrand_IdAndClientChain_IdNot(String brandId,String chainId);
    boolean existsByClientSubzone_IdAndClientBrand_IdNot(String subzoneId,String brandId);

}
