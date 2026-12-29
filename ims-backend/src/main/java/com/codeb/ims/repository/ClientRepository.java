package com.codeb.ims.repository;
import com.codeb.ims.entity.Client;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;
import java.util.*;
public interface ClientRepository extends JpaRepository<Client, String> {
    boolean existsByClientGroup_Id(String groupId);

}
