package com.example.karyawan.controller;

import com.example.karyawan.dto.request.ApprovalRequest;
import com.example.karyawan.dto.request.LeaveRequestDto;
import com.example.karyawan.dto.response.ApiResponse;
import com.example.karyawan.dto.response.LeaveResponse;
import com.example.karyawan.service.LeaveService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/leaves")
@RequiredArgsConstructor
@Tag(name = "Leave Request", description = "Pengajuan dan manajemen cuti karyawan")
public class LeaveController {

    private final LeaveService leaveService;

    @PostMapping
    @Operation(summary = "Ajukan cuti (Employee)")
    public ResponseEntity<ApiResponse<LeaveResponse>> createLeave(@Valid @RequestBody LeaveRequestDto dto) {
        LeaveResponse response = leaveService.createLeave(dto);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Pengajuan cuti berhasil dibuat", response));
    }

    @GetMapping("/history")
    @Operation(summary = "Lihat histori cuti (Employee: hanya milik sendiri | Manager: semua)")
    public ResponseEntity<ApiResponse<Page<LeaveResponse>>> getHistory(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "createdAt") String sort,
            @RequestParam(defaultValue = "desc") String direction) {
        Sort.Direction dir = direction.equalsIgnoreCase("asc") ? Sort.Direction.ASC : Sort.Direction.DESC;
        Pageable pageable = PageRequest.of(page, size, Sort.by(dir, sort));
        return ResponseEntity.ok(ApiResponse.ok("Data histori cuti", leaveService.getLeaveHistory(pageable)));
    }

    @GetMapping
    @Operation(summary = "Lihat semua pengajuan cuti (Manager only)")
    public ResponseEntity<ApiResponse<Page<LeaveResponse>>> getAllLeaves(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "createdAt") String sort,
            @RequestParam(defaultValue = "desc") String direction) {
        Sort.Direction dir = direction.equalsIgnoreCase("asc") ? Sort.Direction.ASC : Sort.Direction.DESC;
        Pageable pageable = PageRequest.of(page, size, Sort.by(dir, sort));
        return ResponseEntity.ok(ApiResponse.ok("Seluruh data cuti karyawan", leaveService.getAllLeaves(pageable)));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Detail pengajuan cuti berdasarkan ID")
    public ResponseEntity<ApiResponse<LeaveResponse>> getById(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok("Detail pengajuan cuti", leaveService.getLeaveById(id)));
    }

    @PatchMapping("/{id}/approve")
    @Operation(summary = "Approve cuti (Manager only)")
    public ResponseEntity<ApiResponse<LeaveResponse>> approve(
            @PathVariable Long id,
            @RequestBody(required = false) ApprovalRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Cuti berhasil disetujui", leaveService.approveLeave(id, request)));
    }

    @PatchMapping("/{id}/reject")
    @Operation(summary = "Reject cuti (Manager only)")
    public ResponseEntity<ApiResponse<LeaveResponse>> reject(
            @PathVariable Long id,
            @RequestBody(required = false) ApprovalRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Cuti berhasil ditolak", leaveService.rejectLeave(id, request)));
    }
}
