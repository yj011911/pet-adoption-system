package com.example.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.mapper.*;
import com.example.service.PetHealthService;
import lombok.RequiredArgsConstructor;
import com.example.model.*;
import com.example.model.dto.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@Service
@RequiredArgsConstructor
public class PetHealthServiceImpl implements PetHealthService {

    private final VaccinationMapper vaccinationMapper;
    private final MedicalRecordMapper medicalRecordMapper;
    private final HealthCheckupMapper healthCheckupMapper;
    private final PetMetricMapper petMetricMapper;
    private final PetMapper petMapper;

    // ===== Vaccinations =====

    @Override
    public List<Vaccination> getVaccinations(Integer petId) {
        return vaccinationMapper.selectList(
            new LambdaQueryWrapper<Vaccination>()
                .eq(Vaccination::getPetId, petId)
                .orderByDesc(Vaccination::getVaccinateDate)
        );
    }

    @Override
    public Vaccination addVaccination(Vaccination v) {
        vaccinationMapper.insert(v);
        return v;
    }

    @Override
    public Vaccination updateVaccination(Vaccination v) {
        vaccinationMapper.updateById(v);
        return vaccinationMapper.selectById(v.getId());
    }

    @Override
    public void deleteVaccination(Integer id) {
        vaccinationMapper.deleteById(id);
    }

    // ===== Medical Records =====

    @Override
    public List<MedicalRecord> getMedicalRecords(Integer petId) {
        return medicalRecordMapper.selectList(
            new LambdaQueryWrapper<MedicalRecord>()
                .eq(MedicalRecord::getPetId, petId)
                .orderByDesc(MedicalRecord::getVisitDate)
        );
    }

    @Override
    public MedicalRecord addMedicalRecord(MedicalRecord r) {
        medicalRecordMapper.insert(r);
        return r;
    }

    @Override
    public MedicalRecord updateMedicalRecord(MedicalRecord r) {
        medicalRecordMapper.updateById(r);
        return medicalRecordMapper.selectById(r.getId());
    }

    @Override
    public void deleteMedicalRecord(Integer id) {
        medicalRecordMapper.deleteById(id);
    }

    // ===== Health Checkups =====

    @Override
    public List<HealthCheckup> getCheckups(Integer petId) {
        return healthCheckupMapper.selectList(
            new LambdaQueryWrapper<HealthCheckup>()
                .eq(HealthCheckup::getPetId, petId)
                .orderByAsc(HealthCheckup::getNextDate)
        );
    }

    @Override
    public HealthCheckup addCheckup(HealthCheckup c) {
        if (c.getReminderSent() == null) c.setReminderSent(0);
        if (c.getIntervalDays() == null) c.setIntervalDays(365);
        healthCheckupMapper.insert(c);
        return c;
    }

    @Override
    public HealthCheckup updateCheckup(HealthCheckup c) {
        healthCheckupMapper.updateById(c);
        return healthCheckupMapper.selectById(c.getId());
    }

    @Override
    public void deleteCheckup(Integer id) {
        healthCheckupMapper.deleteById(id);
    }

    @Override
    @Transactional
    public void completeCheckup(Integer id) {
        HealthCheckup checkup = healthCheckupMapper.selectById(id);
        if (checkup == null) throw new RuntimeException("体检计划不存在");
        checkup.setReminderSent(1);
        checkup.setLastDate(LocalDate.now());
        checkup.setNextDate(LocalDate.now().plusDays(
            checkup.getIntervalDays() != null ? checkup.getIntervalDays() : 365
        ));
        // Reset for next cycle
        healthCheckupMapper.updateById(checkup);

        // Create a new checkup entry for the next cycle
        HealthCheckup nextCycle = new HealthCheckup();
        nextCycle.setPetId(checkup.getPetId());
        nextCycle.setCheckupType(checkup.getCheckupType());
        nextCycle.setLastDate(null);
        nextCycle.setNextDate(checkup.getNextDate());
        nextCycle.setReminderSent(0);
        nextCycle.setIntervalDays(checkup.getIntervalDays());
        nextCycle.setNotes(checkup.getNotes());
        healthCheckupMapper.insert(nextCycle);
    }

    // ===== Pet Metrics =====

    @Override
    public List<PetMetric> getMetrics(Integer petId) {
        return petMetricMapper.selectList(
            new LambdaQueryWrapper<PetMetric>()
                .eq(PetMetric::getPetId, petId)
                .orderByAsc(PetMetric::getRecordDate)
        );
    }

    @Override
    public PetMetric addMetric(PetMetric m) {
        petMetricMapper.insert(m);
        return m;
    }

    @Override
    public void deleteMetric(Integer id) {
        petMetricMapper.deleteById(id);
    }

    // ===== Summary =====

    @Override
    public PetHealthSummary getHealthSummary(Integer petId) {
        Pet pet = petMapper.selectById(petId);
        if (pet == null) throw new RuntimeException("宠物不存在");

        PetHealthSummary summary = new PetHealthSummary();
        summary.setPetId(petId);
        summary.setPetName(pet.getName());
        summary.setHealthStatus(pet.getHealthStatus());

        List<Vaccination> vaccinations = getVaccinations(petId);
        List<MedicalRecord> medicalRecords = getMedicalRecords(petId);
        List<HealthCheckup> checkups = getCheckups(petId);
        List<PetMetric> metrics = getMetrics(petId);

        summary.setVaccinations(vaccinations);
        summary.setMedicalRecords(medicalRecords);
        summary.setCheckups(checkups);
        summary.setMetrics(metrics);

        summary.setOverdueVaccineCount(vaccinations.stream()
            .filter(v -> v.getNextDate() != null && v.getNextDate().isBefore(LocalDate.now()))
            .count());

        summary.setOverdueCheckupCount(checkups.stream()
            .filter(c -> c.getReminderSent() != null && c.getReminderSent() == 0
                && c.getNextDate() != null && c.getNextDate().isBefore(LocalDate.now()))
            .count());

        summary.setTotalMedicalVisits(medicalRecords.size());

        summary.setTimeline(getTimeline(petId));

        return summary;
    }

    // ===== Timeline =====

    @Override
    public List<HealthTimelineItem> getTimeline(Integer petId) {
        List<HealthTimelineItem> timeline = new ArrayList<>();
        LocalDate today = LocalDate.now();

        // Add vaccination events
        for (Vaccination v : getVaccinations(petId)) {
            String status = "normal";
            if (v.getNextDate() != null && v.getNextDate().isBefore(today)) {
                status = "danger";
            } else if (v.getNextDate() != null && v.getNextDate().isBefore(today.plusDays(30))) {
                status = "warning";
            }
            timeline.add(new HealthTimelineItem(
                "vaccination",
                "接种疫苗: " + v.getVaccineName(),
                v.getHospital() != null ? "医院: " + v.getHospital() : null,
                v.getVaccinateDate(),
                status
            ));
        }

        // Add medical records
        for (MedicalRecord m : getMedicalRecords(petId)) {
            timeline.add(new HealthTimelineItem(
                "medical",
                "就诊记录",
                m.getDiagnosis() != null ? "诊断: " + m.getDiagnosis() : m.getSymptoms(),
                m.getVisitDate(),
                "normal"
            ));
        }

        // Add checkups
        for (HealthCheckup c : getCheckups(petId)) {
            String status = "normal";
            if (c.getReminderSent() != null && c.getReminderSent() == 0
                && c.getNextDate().isBefore(today)) {
                status = "danger";
            }
            String desc = c.getLastDate() != null
                ? "上次体检: " + c.getLastDate()
                : "尚未体检";
            timeline.add(new HealthTimelineItem(
                "checkup",
                c.getCheckupType(),
                desc,
                c.getNextDate(),
                status
            ));
        }

        // Sort by date descending
        timeline.sort(Comparator.comparing(HealthTimelineItem::getDate, Comparator.nullsLast(Comparator.reverseOrder())));
        return timeline;
    }

    @Override
    public List<HealthCheckup> getPendingReminders() {
        return healthCheckupMapper.selectDueReminders();
    }

    // ===== Auto-calculate Health Status =====

    @Override
    public String calculateHealthStatus(Integer petId) {
        List<Vaccination> vaccinations = getVaccinations(petId);
        List<MedicalRecord> medicalRecords = getMedicalRecords(petId);
        List<HealthCheckup> checkups = getCheckups(petId);
        LocalDate today = LocalDate.now();

        // Scoring: start at 100, deduct points
        int score = 100;

        // Deduct for overdue vaccines (-15 each, max -30)
        long overdueVaccines = vaccinations.stream()
            .filter(v -> v.getNextDate() != null && v.getNextDate().isBefore(today))
            .count();
        score -= (int) Math.min(overdueVaccines * 15, 30);

        // Deduct for recent medical visits in last 30 days (-10 each, max -20)
        long recentVisits = medicalRecords.stream()
            .filter(m -> m.getVisitDate() != null && !m.getVisitDate().isBefore(today.minusDays(30)))
            .count();
        score -= (int) Math.min(recentVisits * 10, 20);

        // Deduct for overdue checkups (-15 each, max -15)
        long overdueCheckups = checkups.stream()
            .filter(c -> c.getReminderSent() != null && c.getReminderSent() == 0
                && c.getNextDate().isBefore(today))
            .count();
        score -= (int) Math.min(overdueCheckups * 15, 15);

        // Bonus for having vaccination records (+5 if has any)
        if (!vaccinations.isEmpty()) score = Math.min(score + 5, 100);

        // Map score to status
        if (score >= 85) return "优秀";
        if (score >= 65) return "良好";
        if (score >= 40) return "一般";
        return "较差";
    }

    @Override
    public void updatePetHealthStatus(Integer petId, String status) {
        Pet pet = petMapper.selectById(petId);
        if (pet == null) throw new RuntimeException("宠物不存在");
        pet.setHealthStatus(status);
        petMapper.updateById(pet);
    }

    // ===== Export Health Report =====

    @Override
    public void exportHealthReport(Integer petId, jakarta.servlet.http.HttpServletResponse response) {
        Pet pet = petMapper.selectById(petId);
        if (pet == null) throw new RuntimeException("宠物不存在");

        try (org.apache.poi.xssf.usermodel.XSSFWorkbook workbook = new org.apache.poi.xssf.usermodel.XSSFWorkbook()) {
            // Header style
            org.apache.poi.ss.usermodel.CellStyle headerStyle = workbook.createCellStyle();
            org.apache.poi.ss.usermodel.Font headerFont = workbook.createFont();
            headerFont.setBold(true);
            headerFont.setFontHeightInPoints((short) 12);
            headerStyle.setFont(headerFont);
            headerStyle.setFillForegroundColor(org.apache.poi.ss.usermodel.IndexedColors.GREY_25_PERCENT.getIndex());
            headerStyle.setFillPattern(org.apache.poi.ss.usermodel.FillPatternType.SOLID_FOREGROUND);
            headerStyle.setAlignment(org.apache.poi.ss.usermodel.HorizontalAlignment.CENTER);

            // Title style
            org.apache.poi.ss.usermodel.CellStyle titleStyle = workbook.createCellStyle();
            org.apache.poi.ss.usermodel.Font titleFont = workbook.createFont();
            titleFont.setBold(true);
            titleFont.setFontHeightInPoints((short) 16);
            titleStyle.setFont(titleFont);

            // ===== Sheet 1: Overview =====
            org.apache.poi.ss.usermodel.Sheet overviewSheet = workbook.createSheet("健康概览");
            org.apache.poi.ss.usermodel.Row titleRow = overviewSheet.createRow(0);
            org.apache.poi.ss.usermodel.Cell titleCell = titleRow.createCell(0);
            titleCell.setCellValue(pet.getName() + " - 健康档案报告");
            titleCell.setCellStyle(titleStyle);
            overviewSheet.addMergedRegion(new org.apache.poi.ss.util.CellRangeAddress(0, 0, 0, 3));

            org.apache.poi.ss.usermodel.Row infoRow = overviewSheet.createRow(2);
            infoRow.createCell(0).setCellValue("名字: " + pet.getName());
            infoRow.createCell(1).setCellValue("种类: " + (pet.getSpecies() != null ? pet.getSpecies() : ""));
            infoRow.createCell(2).setCellValue("年龄: " + pet.getAge());
            infoRow.createCell(3).setCellValue("健康状态: " + (pet.getHealthStatus() != null ? pet.getHealthStatus() : ""));

            // Stats
            List<Vaccination> vaccinations = getVaccinations(petId);
            List<MedicalRecord> medicalRecords = getMedicalRecords(petId);
            List<HealthCheckup> checkups = getCheckups(petId);
            List<PetMetric> metricsList = getMetrics(petId);

            org.apache.poi.ss.usermodel.Row statsRow = overviewSheet.createRow(4);
            statsRow.createCell(0).setCellValue("疫苗记录数: " + vaccinations.size());
            statsRow.createCell(1).setCellValue("病历记录数: " + medicalRecords.size());
            statsRow.createCell(2).setCellValue("体检计划数: " + checkups.size());
            statsRow.createCell(3).setCellValue("体征记录数: " + metricsList.size());
            for (int i = 0; i < 4; i++) overviewSheet.setColumnWidth(i, 5000);

            // ===== Sheet 2: Vaccinations =====
            org.apache.poi.ss.usermodel.Sheet vacSheet = workbook.createSheet("疫苗记录");
            String[] vacHeaders = {"疫苗名称", "接种日期", "下次接种", "批号", "兽医", "医院", "备注"};
            org.apache.poi.ss.usermodel.Row vacHeaderRow = vacSheet.createRow(0);
            for (int i = 0; i < vacHeaders.length; i++) {
                org.apache.poi.ss.usermodel.Cell cell = vacHeaderRow.createCell(i);
                cell.setCellValue(vacHeaders[i]);
                cell.setCellStyle(headerStyle);
                vacSheet.setColumnWidth(i, 4000);
            }
            for (int i = 0; i < vaccinations.size(); i++) {
                Vaccination v = vaccinations.get(i);
                org.apache.poi.ss.usermodel.Row row = vacSheet.createRow(i + 1);
                row.createCell(0).setCellValue(v.getVaccineName() != null ? v.getVaccineName() : "");
                row.createCell(1).setCellValue(v.getVaccinateDate() != null ? v.getVaccinateDate().toString() : "");
                row.createCell(2).setCellValue(v.getNextDate() != null ? v.getNextDate().toString() : "");
                row.createCell(3).setCellValue(v.getVaccineBatch() != null ? v.getVaccineBatch() : "");
                row.createCell(4).setCellValue(v.getVeterinarian() != null ? v.getVeterinarian() : "");
                row.createCell(5).setCellValue(v.getHospital() != null ? v.getHospital() : "");
                row.createCell(6).setCellValue(v.getNotes() != null ? v.getNotes() : "");
            }

            // ===== Sheet 3: Medical Records =====
            org.apache.poi.ss.usermodel.Sheet medSheet = workbook.createSheet("病历记录");
            String[] medHeaders = {"就诊日期", "症状", "诊断", "处方", "治疗方案", "费用", "医院", "兽医"};
            org.apache.poi.ss.usermodel.Row medHeaderRow = medSheet.createRow(0);
            for (int i = 0; i < medHeaders.length; i++) {
                org.apache.poi.ss.usermodel.Cell cell = medHeaderRow.createCell(i);
                cell.setCellValue(medHeaders[i]);
                cell.setCellStyle(headerStyle);
                medSheet.setColumnWidth(i, 4000);
            }
            for (int i = 0; i < medicalRecords.size(); i++) {
                MedicalRecord m = medicalRecords.get(i);
                org.apache.poi.ss.usermodel.Row row = medSheet.createRow(i + 1);
                row.createCell(0).setCellValue(m.getVisitDate() != null ? m.getVisitDate().toString() : "");
                row.createCell(1).setCellValue(m.getSymptoms() != null ? m.getSymptoms() : "");
                row.createCell(2).setCellValue(m.getDiagnosis() != null ? m.getDiagnosis() : "");
                row.createCell(3).setCellValue(m.getPrescription() != null ? m.getPrescription() : "");
                row.createCell(4).setCellValue(m.getTreatment() != null ? m.getTreatment() : "");
                row.createCell(5).setCellValue(m.getCost() != null ? m.getCost().toString() : "");
                row.createCell(6).setCellValue(m.getHospital() != null ? m.getHospital() : "");
                row.createCell(7).setCellValue(m.getVeterinarian() != null ? m.getVeterinarian() : "");
            }

            // ===== Sheet 4: Checkups =====
            org.apache.poi.ss.usermodel.Sheet checkupSheet = workbook.createSheet("体检计划");
            String[] checkupHeaders = {"体检类型", "上次体检", "下次体检", "间隔天数", "状态"};
            org.apache.poi.ss.usermodel.Row checkupHeaderRow = checkupSheet.createRow(0);
            for (int i = 0; i < checkupHeaders.length; i++) {
                org.apache.poi.ss.usermodel.Cell cell = checkupHeaderRow.createCell(i);
                cell.setCellValue(checkupHeaders[i]);
                cell.setCellStyle(headerStyle);
                checkupSheet.setColumnWidth(i, 4000);
            }
            for (int i = 0; i < checkups.size(); i++) {
                HealthCheckup c = checkups.get(i);
                org.apache.poi.ss.usermodel.Row row = checkupSheet.createRow(i + 1);
                row.createCell(0).setCellValue(c.getCheckupType() != null ? c.getCheckupType() : "");
                row.createCell(1).setCellValue(c.getLastDate() != null ? c.getLastDate().toString() : "");
                row.createCell(2).setCellValue(c.getNextDate() != null ? c.getNextDate().toString() : "");
                row.createCell(3).setCellValue(c.getIntervalDays() != null ? c.getIntervalDays() : 365);
                row.createCell(4).setCellValue(c.getReminderSent() != null && c.getReminderSent() == 1 ? "已完成" : "待完成");
            }

            // ===== Sheet 5: Metrics =====
            org.apache.poi.ss.usermodel.Sheet metricSheet = workbook.createSheet("体征数据");
            String[] metricHeaders = {"日期", "体重(kg)", "体温(C)", "心率(次/分)", "备注"};
            org.apache.poi.ss.usermodel.Row metricHeaderRow = metricSheet.createRow(0);
            for (int i = 0; i < metricHeaders.length; i++) {
                org.apache.poi.ss.usermodel.Cell cell = metricHeaderRow.createCell(i);
                cell.setCellValue(metricHeaders[i]);
                cell.setCellStyle(headerStyle);
                metricSheet.setColumnWidth(i, 4000);
            }
            for (int i = 0; i < metricsList.size(); i++) {
                PetMetric m = metricsList.get(i);
                org.apache.poi.ss.usermodel.Row row = metricSheet.createRow(i + 1);
                row.createCell(0).setCellValue(m.getRecordDate() != null ? m.getRecordDate().toString() : "");
                row.createCell(1).setCellValue(m.getWeight() != null ? m.getWeight().toString() : "");
                row.createCell(2).setCellValue(m.getTemperature() != null ? m.getTemperature().toString() : "");
                row.createCell(3).setCellValue(m.getHeartRate() != null ? String.valueOf(m.getHeartRate()) : "");
                row.createCell(4).setCellValue(m.getNotes() != null ? m.getNotes() : "");
            }

            // Write response
            response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
            response.setHeader("Content-Disposition",
                "attachment; filename=" + java.net.URLEncoder.encode(pet.getName() + "-健康报告.xlsx", "UTF-8"));
            workbook.write(response.getOutputStream());

        } catch (Exception e) {
            throw new RuntimeException("导出健康报告失败: " + e.getMessage(), e);
        }
    }
}
