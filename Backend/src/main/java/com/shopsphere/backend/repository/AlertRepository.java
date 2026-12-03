package com.shopsphere.backend.repository;

import com.shopsphere.backend.entity.Alert;
import com.shopsphere.backend.entity.AlertStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

// Spring Data JPA: we write only the interface; Spring writes the SQL from the method names
public interface AlertRepository extends JpaRepository<Alert, Long> {

    // Derived query: SELECT * FROM alerts ORDER BY id DESC  (newest first)
    List<Alert> findAllByOrderByIdDesc();

    // Derived query: SELECT * FROM alerts WHERE status = ? ORDER BY id DESC
    List<Alert> findByStatusOrderByIdDesc(AlertStatus status);
}
