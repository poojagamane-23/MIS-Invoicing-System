package com.codeb.ims.repository;
import com.codeb.ims.entity.Chain;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;
import java.util.*;
public interface ChainRepository extends JpaRepository<Chain, String> {

}
