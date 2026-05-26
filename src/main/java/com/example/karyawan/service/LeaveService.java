package com.example.karyawan.service;

import com.example.karyawan.dto.request.ApprovalRequest;
import com.example.karyawan.dto.request.LeaveRequestDto;
import com.example.karyawan.dto.response.LeaveResponse;
import com.example.karyawan.entity.LeaveRequest;
import com.example.karyawan.entity.User;
import com.example.karyawan.enums.LeaveStatus;
import com.example.karyawan.enums.Role;
import com.example.karyawan.exception.BadRequestException;
import com.example.karyawan.exception.ForbiddenException;
import com.example.karyawan.exception.ResourceNotFoundException;
import com.example.karyawan.repository.LeaveRequestRepository;
import com.example.karyawan.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.karyawan.enums.LeaveStatus;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Service
@RequiredArgsConstructor
public class LeaveService {

    private final LeaveRequestRepository leaveRepository;
    private final UserRepository userRepository;

    // ----------------------------------------------------------------
    // Helper: get current authenticated user
    // ----------------------------------------------------------------
    private User currentUser() {
        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User tidak ditemukan"));
    }

    // ----------------------------------------------------------------
    // Map entity -> response DTO
    // ----------------------------------------------------------------
    private LeaveResponse toResponse(LeaveRequest lr) {
        int days = (int) ChronoUnit.DAYS.between(lr.getStartDate(), lr.getEndDate()) + 1;
        return LeaveResponse.builder()
                .id(lr.getId())
                .employeeId(lr.getEmployee().getId())
                .employeeName(lr.getEmployee().getName())
                .startDate(lr.getStartDate())
                .endDate(lr.getEndDate())
                .totalDays(days)
                .reason(lr.getReason())
                .status(lr.getStatus())
                .approvedByName(lr.getApprovedBy() != null ? lr.getApprovedBy().getName() : null)
                .notes(lr.getNotes())
                .createdAt(lr.getCreatedAt())
                .updatedAt(lr.getUpdatedAt())
                .build();
    }

    // ----------------------------------------------------------------
    // Create leave request
    // ----------------------------------------------------------------
    @Transactional
    @CacheEvict(value = "leaveHistory", allEntries = true)
    public LeaveResponse createLeave(LeaveRequestDto dto) {
        User employee = currentUser();

        // 1. Date validation
        if (dto.getStartDate().isAfter(dto.getEndDate())) {
            throw new BadRequestException("Tanggal mulai tidak boleh lebih besar dari tanggal selesai");
        }

        int requestedDays = (int) ChronoUnit.DAYS.between(dto.getStartDate(), dto.getEndDate()) + 1;
        int year = dto.getStartDate().getYear();
        LocalDate startOfYear = LocalDate.of(year, 1, 1);
        LocalDate endOfYear = LocalDate.of(year, 12, 31);

        // 2. Quota validation
        List<LeaveRequest> approvedThisYear = leaveRepository
                .findApprovedByEmployeeAndYear(employee.getId(), LeaveStatus.APPROVED, startOfYear, endOfYear);
        int usedDays = approvedThisYear.stream()
                .mapToInt(lr -> (int) ChronoUnit.DAYS.between(lr.getStartDate(), lr.getEndDate()) + 1)
                .sum();
        if (usedDays + requestedDays > employee.getLeaveQuota()) {
            throw new BadRequestException(
                    "Quota cuti tidak mencukupi. Sisa quota: " + (employee.getLeaveQuota() - usedDays) + " hari");
        }

        // 3. Overlap validation
        boolean overlap = leaveRepository.existsOverlappingApprovedLeave(
                employee.getId(), dto.getStartDate(), dto.getEndDate());
        if (overlap) {
            throw new BadRequestException("Terdapat cuti yang sudah disetujui pada tanggal yang sama");
        }

        LeaveRequest lr = LeaveRequest.builder()
                .employee(employee)
                .startDate(dto.getStartDate())
                .endDate(dto.getEndDate())
                .reason(dto.getReason())
                .status(LeaveStatus.PENDING)
                .build();

        return toResponse(leaveRepository.save(lr));
    }

    // ----------------------------------------------------------------
    // Get leave history (employee: own; manager: all)
    // ----------------------------------------------------------------
    @Cacheable(value = "leaveHistory", key = "#pageable.pageNumber + '-' + #pageable.pageSize")
    @Transactional(readOnly = true)
    public Page<LeaveResponse> getLeaveHistory(Pageable pageable) {
        User user = currentUser();
        if (user.getRole() == Role.MANAGER) {
            return leaveRepository.findAll(pageable).map(this::toResponse);
        }
        return leaveRepository.findByEmployeeId(user.getId(), pageable).map(this::toResponse);
    }

    // ----------------------------------------------------------------
    // Get all leave requests — MANAGER only
    // ----------------------------------------------------------------
    @Transactional(readOnly = true)
    public Page<LeaveResponse> getAllLeaves(Pageable pageable) {
        User user = currentUser();
        if (user.getRole() != Role.MANAGER) {
            throw new ForbiddenException("Hanya manager yang dapat melihat seluruh data cuti");
        }
        return leaveRepository.findAll(pageable).map(this::toResponse);
    }

    // ----------------------------------------------------------------
    // Approve leave — MANAGER only
    // ----------------------------------------------------------------
    @Transactional
    @CacheEvict(value = "leaveHistory", allEntries = true)
    public LeaveResponse approveLeave(Long id, ApprovalRequest request) {
        User manager = currentUser();
        if (manager.getRole() != Role.MANAGER) {
            throw new ForbiddenException("Hanya manager yang dapat menyetujui cuti");
        }

        LeaveRequest lr = leaveRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Pengajuan cuti tidak ditemukan: " + id));

        if (lr.getStatus() != LeaveStatus.PENDING) {
            throw new BadRequestException("Hanya pengajuan dengan status PENDING yang dapat diproses");
        }

        lr.setStatus(LeaveStatus.APPROVED);
        lr.setApprovedBy(manager);
        lr.setNotes(request != null ? request.getNotes() : null);

        return toResponse(leaveRepository.save(lr));
    }

    // ----------------------------------------------------------------
    // Reject leave — MANAGER only
    // ----------------------------------------------------------------
    @Transactional
    @CacheEvict(value = "leaveHistory", allEntries = true)
    public LeaveResponse rejectLeave(Long id, ApprovalRequest request) {
        User manager = currentUser();
        if (manager.getRole() != Role.MANAGER) {
            throw new ForbiddenException("Hanya manager yang dapat menolak cuti");
        }

        LeaveRequest lr = leaveRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Pengajuan cuti tidak ditemukan: " + id));

        if (lr.getStatus() != LeaveStatus.PENDING) {
            throw new BadRequestException("Hanya pengajuan dengan status PENDING yang dapat diproses");
        }

        lr.setStatus(LeaveStatus.REJECTED);
        lr.setApprovedBy(manager);
        lr.setNotes(request != null ? request.getNotes() : null);

        return toResponse(leaveRepository.save(lr));
    }

    // ----------------------------------------------------------------
    // Get single leave by id
    // ----------------------------------------------------------------
    @Transactional(readOnly = true)
    public LeaveResponse getLeaveById(Long id) {
        User user = currentUser();
        LeaveRequest lr = leaveRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Pengajuan cuti tidak ditemukan: " + id));

        if (user.getRole() != Role.MANAGER && !lr.getEmployee().getId().equals(user.getId())) {
            throw new ForbiddenException("Anda tidak memiliki akses ke data ini");
        }

        return toResponse(lr);
    }
}
