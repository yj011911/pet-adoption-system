package com.example.controller;

import com.example.Result;
import com.example.service.PetHealthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import com.example.model.*;
import com.example.model.dto.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/pets/{petId}/health")
@RequiredArgsConstructor
@Tag(name = "宠物健康档案", description = "疫苗、病历、体检、体重体温记录")
public class PetHealthController {

    private final PetHealthService healthService;

    // ===== 疫苗记录 =====

    @GetMapping("/vaccinations")
    @Operation(summary = "获取疫苗记录列表")
    public Result<List<Vaccination>> getVaccinations(@PathVariable Integer petId) {
        return Result.success(healthService.getVaccinations(petId));
    }

    @PostMapping("/vaccinations")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "新增疫苗记录")
    public Result<Vaccination> addVaccination(
            @PathVariable Integer petId,
            @Valid @RequestBody Vaccination v) {
        v.setPetId(petId);
        return Result.success(healthService.addVaccination(v));
    }

    @PutMapping("/vaccinations/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "更新疫苗记录")
    public Result<Vaccination> updateVaccination(
            @PathVariable Integer id,
            @Valid @RequestBody Vaccination v) {
        v.setId(id);
        return Result.success(healthService.updateVaccination(v));
    }

    @DeleteMapping("/vaccinations/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "删除疫苗记录")
    public Result<Void> deleteVaccination(@PathVariable Integer id) {
        healthService.deleteVaccination(id);
        return Result.success();
    }

    // ===== 病历记录 =====

    @GetMapping("/medical-records")
    @Operation(summary = "获取病历记录列表")
    public Result<List<MedicalRecord>> getMedicalRecords(@PathVariable Integer petId) {
        return Result.success(healthService.getMedicalRecords(petId));
    }

    @PostMapping("/medical-records")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "新增病历记录")
    public Result<MedicalRecord> addMedicalRecord(
            @PathVariable Integer petId,
            @Valid @RequestBody MedicalRecord r) {
        r.setPetId(petId);
        return Result.success(healthService.addMedicalRecord(r));
    }

    @PutMapping("/medical-records/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "更新病历记录")
    public Result<MedicalRecord> updateMedicalRecord(
            @PathVariable Integer id,
            @Valid @RequestBody MedicalRecord r) {
        r.setId(id);
        return Result.success(healthService.updateMedicalRecord(r));
    }

    @DeleteMapping("/medical-records/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "删除病历记录")
    public Result<Void> deleteMedicalRecord(@PathVariable Integer id) {
        healthService.deleteMedicalRecord(id);
        return Result.success();
    }

    // ===== 体检计划 =====

    @GetMapping("/checkups")
    @Operation(summary = "获取体检计划列表")
    public Result<List<HealthCheckup>> getCheckups(@PathVariable Integer petId) {
        return Result.success(healthService.getCheckups(petId));
    }

    @PostMapping("/checkups")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "新增体检计划")
    public Result<HealthCheckup> addCheckup(
            @PathVariable Integer petId,
            @Valid @RequestBody HealthCheckup c) {
        c.setPetId(petId);
        return Result.success(healthService.addCheckup(c));
    }

    @PutMapping("/checkups/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "更新体检计划")
    public Result<HealthCheckup> updateCheckup(
            @PathVariable Integer id,
            @Valid @RequestBody HealthCheckup c) {
        c.setId(id);
        return Result.success(healthService.updateCheckup(c));
    }

    @DeleteMapping("/checkups/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "删除体检计划")
    public Result<Void> deleteCheckup(@PathVariable Integer id) {
        healthService.deleteCheckup(id);
        return Result.success();
    }

    @PostMapping("/checkups/{id}/complete")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "标记体检完成并自动续期")
    public Result<Void> completeCheckup(@PathVariable Integer id) {
        healthService.completeCheckup(id);
        return Result.success();
    }

    // ===== 体重体温记录 =====

    @GetMapping("/metrics")
    @Operation(summary = "获取体重体温记录")
    public Result<List<PetMetric>> getMetrics(@PathVariable Integer petId) {
        return Result.success(healthService.getMetrics(petId));
    }

    @PostMapping("/metrics")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "新增体重体温记录")
    public Result<PetMetric> addMetric(
            @PathVariable Integer petId,
            @Valid @RequestBody PetMetric m) {
        m.setPetId(petId);
        return Result.success(healthService.addMetric(m));
    }

    @DeleteMapping("/metrics/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "删除体重体温记录")
    public Result<Void> deleteMetric(@PathVariable Integer id) {
        healthService.deleteMetric(id);
        return Result.success();
    }

    // ===== 汇总 & 时间线 =====

    @GetMapping("/summary")
    @Operation(summary = "获取健康档案汇总")
    public Result<PetHealthSummary> getSummary(@PathVariable Integer petId) {
        return Result.success(healthService.getHealthSummary(petId));
    }

    @GetMapping("/timeline")
    @Operation(summary = "获取健康时间线")
    public Result<List<HealthTimelineItem>> getTimeline(@PathVariable Integer petId) {
        return Result.success(healthService.getTimeline(petId));
    }

    @PostMapping("/recalculate-status")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "重新计算健康状态并保存到数据库")
    public Result<String> recalculateStatus(@PathVariable Integer petId) {
        String newStatus = healthService.calculateHealthStatus(petId);
        // 将计算出的新状态保存到数据库
        healthService.updatePetHealthStatus(petId, newStatus);
        return Result.success(newStatus);
    }

    @GetMapping("/export-report")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "导出宠物健康报告(Excel)")
    public void exportHealthReport(
            @PathVariable Integer petId,
            jakarta.servlet.http.HttpServletResponse response) {
        healthService.exportHealthReport(petId, response);
    }
}
