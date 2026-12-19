package com.rental.vehicle_service.repository;

import com.rental.vehicle_service.entity.VehicleDocument;
import com.rental.vehicle_service.enums.DocumentType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface VehicleDocumentRepository extends JpaRepository<VehicleDocument, Long> {

    List<VehicleDocument> findByVehicleId(Long vehicleId);

    List<VehicleDocument> findByVehicleIdAndDocumentType(Long vehicleId, DocumentType documentType);

    Optional<VehicleDocument> findByIdAndVehicleId(Long id, Long vehicleId);
}