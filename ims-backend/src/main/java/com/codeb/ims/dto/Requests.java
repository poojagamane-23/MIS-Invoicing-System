package com.codeb.ims.dto;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;

// JSON request bodies accepted by the REST controllers.
public final class Requests {
    private Requests() {}
    public record Master(
        @Pattern(regexp="[A-Za-z0-9_-]{1,48}") String id,
        @NotBlank @Size(max=150) String name,
        @Size(max=500) String description, String chainId, String subzoneId, String brandId) {}
    public record ZoneRequest(
        @Pattern(regexp="[A-Za-z0-9_-]{1,48}") String id,
        @com.fasterxml.jackson.annotation.JsonAlias("name")
        @NotBlank(message="Zone name is required") @Size(max=50) String zoneName,
        @NotBlank(message="Select a brand") String brandId) {}
    public record BrandRequest(
        @Pattern(regexp="[A-Za-z0-9_-]{1,48}") String id,
        @com.fasterxml.jackson.annotation.JsonAlias("name")
        @NotBlank(message="Brand name is required") @Size(max=50) String brandName,
        @NotBlank(message="Select a company") String chainId) {}
    public record ChainRequest(
        @NotBlank(message="Company name is required") @Size(max=255) String companyName,
        @NotBlank(message="GSTN number is required") @Size(max=15) String gstnNo,
        @NotBlank(message="Select an active group") String groupId) {}
    public record ClientRequest(
        @NotBlank @Size(max=150) String name,
        @NotBlank @Email @Size(max=254) String email,
        @NotBlank @Size(max=30) String phone,
        @NotBlank String group, @NotBlank String chain, @NotBlank String brand, @NotBlank String subzone,
        @Pattern(regexp="^$|[0-9A-Z]{15}") String gstin,
        @Size(max=250) String organization, @Size(max=500) String address) {}
    public record SaleRequest(@NotBlank String clientId,@NotNull LocalDate date,
        @NotBlank @Size(max=500) String description,
        @NotNull @DecimalMin("0.01") @Digits(integer=11,fraction=2) BigDecimal amount,
        @NotBlank String status) {}
    public record EstimateRequest(@NotBlank String clientId,@NotNull LocalDate date,
        @NotBlank @Size(max=100) @com.fasterxml.jackson.annotation.JsonAlias("service") String description,
        @NotNull @Min(1) @Max(10000) @com.fasterxml.jackson.annotation.JsonAlias("qty") Integer quantity,
        @NotNull @DecimalMin("0.01") @Digits(integer=8,fraction=2) @com.fasterxml.jackson.annotation.JsonAlias("costPerUnit") BigDecimal rate,
        @NotNull Integer gst,@NotBlank String status,
        @NotNull LocalDate deliveryDate, @Size(max=100) String deliveryDetails) {}
    public record PaymentRequest(@NotBlank String estimateId,@NotNull LocalDate date,
        @NotNull @DecimalMin("0.01") @Digits(integer=13,fraction=2) BigDecimal amount,
        @NotBlank String method,@NotBlank @Size(max=100) String reference, LocalTime paymentTime) {}
    public record InvoiceEmail(@NotBlank @Email @Size(max=50) String emailId) {}
    public record EmployeeRequest(@NotBlank @Size(max=150) String name,
        @NotBlank @Email @Size(max=254) String email,@NotBlank @Size(max=50) String department,
        @NotBlank @Size(max=100) String designation,@NotBlank String status) {}
    public record AttendanceRequest(@NotBlank String employeeId,@NotNull LocalDate date,@NotBlank String status) {}
    public record LeaveRequestBody(@NotBlank String employeeId,@NotNull LocalDate from,@NotNull LocalDate to,
        @NotBlank @Size(max=500) String reason,@NotBlank String status) {}
    public record PayrollRequest(@NotBlank String employeeId,
        @NotBlank @Pattern(regexp="[0-9]{4}-(0[1-9]|1[0-2])") String month,
        @NotNull @DecimalMin("0") @Digits(integer=11,fraction=2) BigDecimal basic,
        @NotNull @DecimalMin("0") @Digits(integer=11,fraction=2) BigDecimal allowance,
        @NotNull @DecimalMin("0") @Digits(integer=11,fraction=2) BigDecimal deduction,
        @NotBlank String status) {}
}
