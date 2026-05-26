package com.example.karyawan.repository;

import com.example.karyawan.entity.LeaveRequest;
import com.example.karyawan.enums.LeaveStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;

public interface LeaveRequestRepository extends JpaRepository<LeaveRequest, Long> {

    Page<LeaveRequest> findByEmployeeId(Long employeeId, Pageable pageable);

    // All approved leaves for employee within a date range (used for quota calc per year)
    @Query("""
        SELECT lr FROM LeaveRequest lr
        WHERE lr.employee.id = :employeeId
          AND lr.status = :status
          AND lr.startDate >= :startOfYear
          AND lr.startDate <= :endOfYear
    """)
    List<LeaveRequest> findApprovedByEmployeeAndYear(
            @Param("employeeId") Long employeeId,
            @Param("status") LeaveStatus status,
            @Param("startOfYear") LocalDate startOfYear,
            @Param("endOfYear") LocalDate endOfYear);

    // Check overlapping approved leave
    @Query("""
        SELECT COUNT(lr) > 0
        FROM LeaveRequest lr
        WHERE lr.employee.id = :employeeId
          AND lr.status = com.example.karyawan.enums.LeaveStatus.APPROVED
          AND lr.startDate <= :endDate
          AND lr.endDate >= :startDate
    """)
    boolean existsOverlappingApprovedLeave(
            @Param("employeeId") Long employeeId,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate);
}
