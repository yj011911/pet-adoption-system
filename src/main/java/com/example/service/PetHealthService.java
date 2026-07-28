package com.example.service;

import com.example.model.*;
import com.example.model.dto.*;
import java.util.List;

public interface PetHealthService {
    // Vaccinations
    List<Vaccination> getVaccinations(Integer petId);
    Vaccination addVaccination(Vaccination vaccination);
    Vaccination updateVaccination(Vaccination vaccination);
    void deleteVaccination(Integer id);

    // Medical Records
    List<MedicalRecord> getMedicalRecords(Integer petId);
    MedicalRecord addMedicalRecord(MedicalRecord record);
    MedicalRecord updateMedicalRecord(MedicalRecord record);
    void deleteMedicalRecord(Integer id);

    // Health Checkups
    List<HealthCheckup> getCheckups(Integer petId);
    HealthCheckup addCheckup(HealthCheckup checkup);
    HealthCheckup updateCheckup(HealthCheckup checkup);
    void deleteCheckup(Integer id);
    void completeCheckup(Integer id);

    // Pet Metrics
    List<PetMetric> getMetrics(Integer petId);
    PetMetric addMetric(PetMetric metric);
    void deleteMetric(Integer id);

    // Summary & Timeline
    PetHealthSummary getHealthSummary(Integer petId);
    List<HealthTimelineItem> getTimeline(Integer petId);
    List<HealthCheckup> getPendingReminders();

    // Auto-calculate health status based on records
    String calculateHealthStatus(Integer petId);

    // Persist the calculated health status to the database
    void updatePetHealthStatus(Integer petId, String status);

    // Export health report to Excel
    void exportHealthReport(Integer petId, jakarta.servlet.http.HttpServletResponse response);
}
