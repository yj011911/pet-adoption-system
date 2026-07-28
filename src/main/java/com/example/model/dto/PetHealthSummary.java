package com.example.model.dto;

import lombok.Data;
import com.example.model.*;
import java.util.List;

@Data
public class PetHealthSummary {
    private Integer petId;
    private String petName;
    private String healthStatus;

    private List<Vaccination> vaccinations;
    private List<MedicalRecord> medicalRecords;
    private List<HealthCheckup> checkups;
    private List<PetMetric> metrics;

    private long overdueVaccineCount;
    private long overdueCheckupCount;
    private long totalMedicalVisits;

    // Timeline combining all record types
    private List<HealthTimelineItem> timeline;
}
