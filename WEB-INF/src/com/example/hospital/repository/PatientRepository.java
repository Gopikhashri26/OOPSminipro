package com.example.hospital.repository;

import com.example.hospital.model.Patient;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class PatientRepository {
    private final Map<String, Patient> patients = new LinkedHashMap<>();

    public List<Patient> findAll() {
        return new ArrayList<>(patients.values());
    }

    public Patient findById(String id) {
        return patients.get(id);
    }

    public void save(Patient patient) {
        patients.put(patient.getId(), patient);
    }

    public void delete(String id) {
        patients.remove(id);
    }
}

