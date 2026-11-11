package com.example.educontrol.clinic;

import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

public interface PhysicianRepository extends JpaRepository<Physician, UUID> {
    boolean existsByCrm(String crm);
}
