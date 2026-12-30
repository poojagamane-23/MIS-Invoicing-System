package com.codeb.ims.repository;
import com.codeb.ims.entity.Invoice;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;
import java.util.*;
public interface InvoiceRepository extends JpaRepository<Invoice, String> {
    boolean existsByChain_Id(String id);
    Optional<Invoice> findByEstimate_Id(String estimateId);
}
