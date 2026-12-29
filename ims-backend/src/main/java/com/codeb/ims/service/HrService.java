package com.codeb.ims.service;
import com.codeb.ims.dto.Requests.*;
import com.codeb.ims.entity.*;
import com.codeb.ims.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import static com.codeb.ims.service.ServiceSupport.*;

@Service
@Transactional
public class HrService {
    private final EmployeeRepository employees;
    private final AttendanceRepository attendance;
    private final LeaveRequestRepository leaves;
    private final PayrollRepository payroll;
    public HrService(EmployeeRepository employees,AttendanceRepository attendance,LeaveRequestRepository leaves,PayrollRepository payroll){
        this.employees=employees;this.attendance=attendance;this.leaves=leaves;this.payroll=payroll;
    }
    public List<Employee> employees(){return employees.findAll();}
    public Employee employee(String id){return find(employees,id);}
    public Employee saveEmployee(String existingId,EmployeeRequest r){
        Employee e=existingId==null?new Employee():find(employees,existingId);
        if(existingId==null)e.id=id("EMP");
        e.name=r.name().trim();e.email=r.email();e.department=choice(r.department(),"Sales","Finance","Operations","HR","IT");
        e.designation=r.designation();e.status=choice(r.status(),"Active","Inactive");return employees.save(e);
    }
    public void deleteEmployee(String id){find(employees,id);employees.deleteById(id);employees.flush();}

    public List<Attendance> attendance(){return attendance.findAll();}
    public Attendance attendance(String id){return find(attendance,id);}
    public Attendance saveAttendance(String existingId,AttendanceRequest r){
        Attendance a=existingId==null?new Attendance():find(attendance,existingId);
        if(existingId==null)a.id=id("AT");
        a.employee=find(employees,r.employeeId());a.date=r.date();a.status=choice(r.status(),"Present","Absent","Leave");
        return attendance.saveAndFlush(a);
    }
    public void deleteAttendance(String id){find(attendance,id);attendance.deleteById(id);attendance.flush();}

    public List<LeaveRequest> leaves(){return leaves.findAll();}
    public LeaveRequest leave(String id){return find(leaves,id);}
    public LeaveRequest saveLeave(String existingId,LeaveRequestBody r){
        require(!r.to().isBefore(r.from()),"End date must be on or after start date");
        LeaveRequest l=existingId==null?new LeaveRequest():find(leaves,existingId);
        if(existingId==null)l.id=id("LV");
        l.employee=find(employees,r.employeeId());l.from=r.from();l.to=r.to();l.reason=r.reason();
        l.status=choice(r.status(),"Pending","Approved","Rejected");return leaves.save(l);
    }
    public void deleteLeave(String id){find(leaves,id);leaves.deleteById(id);leaves.flush();}

    public List<Payroll> payroll(){return payroll.findAll();}
    public Payroll payroll(String id){return find(payroll,id);}
    public Payroll savePayroll(String existingId,PayrollRequest r){
        require(r.deduction().compareTo(r.basic().add(r.allowance()))<=0,"Deduction cannot exceed gross salary");
        Payroll p=existingId==null?new Payroll():find(payroll,existingId);
        if(existingId==null)p.id=id("PR");
        p.employee=find(employees,r.employeeId());p.month=r.month();p.basic=r.basic();p.allowance=r.allowance();
        p.deduction=r.deduction();p.status=choice(r.status(),"Pending","Paid");return payroll.saveAndFlush(p);
    }
    public void deletePayroll(String id){find(payroll,id);payroll.deleteById(id);payroll.flush();}
}
