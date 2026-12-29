package com.codeb.ims.repository;
import com.codeb.ims.entity.Payment;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;
import java.util.*;
public interface PaymentRepository extends JpaRepository<Payment, String> {
    List<Payment> findByEstimate_Id(String estimateId);
    boolean existsByEstimate_Id(String estimateId);
    boolean existsByReference(String reference);
}
