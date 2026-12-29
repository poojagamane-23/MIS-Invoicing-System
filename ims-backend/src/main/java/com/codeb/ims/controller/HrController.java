package com.codeb.ims.controller;
import com.codeb.ims.dto.Requests.*;
import com.codeb.ims.entity.*;
import com.codeb.ims.service.HrService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api")
public class HrController {
    private final HrService service;
    public HrController(HrService service){this.service=service;}

    @GetMapping("/employees") public List<Employee> employees(){return service.employees();}
    @GetMapping("/employees/{id}") public Employee employee(@PathVariable String id){return service.employee(id);}
    @PostMapping("/employees") @ResponseStatus(HttpStatus.CREATED)
    public Employee addEmployee(@Valid @RequestBody EmployeeRequest r){return service.saveEmployee(null,r);}
    @PutMapping("/employees/{id}") public Employee editEmployee(@PathVariable String id,@Valid @RequestBody EmployeeRequest r){return service.saveEmployee(id,r);}
    @DeleteMapping("/employees/{id}") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteEmployee(@PathVariable String id){service.deleteEmployee(id);}

    @GetMapping("/attendance") public List<Attendance> attendance(){return service.attendance();}
    @GetMapping("/attendance/{id}") public Attendance attendance(@PathVariable String id){return service.attendance(id);}
    @PostMapping("/attendance") @ResponseStatus(HttpStatus.CREATED)
    public Attendance addAttendance(@Valid @RequestBody AttendanceRequest r){return service.saveAttendance(null,r);}
    @PutMapping("/attendance/{id}") public Attendance editAttendance(@PathVariable String id,@Valid @RequestBody AttendanceRequest r){return service.saveAttendance(id,r);}
    @DeleteMapping("/attendance/{id}") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteAttendance(@PathVariable String id){service.deleteAttendance(id);}

    @GetMapping("/leaves") public List<LeaveRequest> leaves(){return service.leaves();}
    @GetMapping("/leaves/{id}") public LeaveRequest leave(@PathVariable String id){return service.leave(id);}
    @PostMapping("/leaves") @ResponseStatus(HttpStatus.CREATED)
    public LeaveRequest addLeave(@Valid @RequestBody LeaveRequestBody r){return service.saveLeave(null,r);}
    @PutMapping("/leaves/{id}") public LeaveRequest editLeave(@PathVariable String id,@Valid @RequestBody LeaveRequestBody r){return service.saveLeave(id,r);}
    @DeleteMapping("/leaves/{id}") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteLeave(@PathVariable String id){service.deleteLeave(id);}

    @GetMapping("/payroll") public List<Payroll> payroll(){return service.payroll();}
    @GetMapping("/payroll/{id}") public Payroll payroll(@PathVariable String id){return service.payroll(id);}
    @PostMapping("/payroll") @ResponseStatus(HttpStatus.CREATED)
    public Payroll addPayroll(@Valid @RequestBody PayrollRequest r){return service.savePayroll(null,r);}
    @PutMapping("/payroll/{id}") public Payroll editPayroll(@PathVariable String id,@Valid @RequestBody PayrollRequest r){return service.savePayroll(id,r);}
    @DeleteMapping("/payroll/{id}") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deletePayroll(@PathVariable String id){service.deletePayroll(id);}
}
