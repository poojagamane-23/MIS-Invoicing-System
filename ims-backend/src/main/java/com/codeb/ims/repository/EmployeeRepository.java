package com.codeb.ims.repository;
import com.codeb.ims.entity.Employee;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;
import java.util.*;
public interface EmployeeRepository extends JpaRepository<Employee, String> {

}
