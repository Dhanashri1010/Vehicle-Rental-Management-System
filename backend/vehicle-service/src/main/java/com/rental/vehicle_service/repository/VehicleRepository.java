package com.rental.vehicle_service.repository;

import com.rental.vehicle_service.entity.Vehicle;
import com.rental.vehicle_service.enums.FuelType;
import com.rental.vehicle_service.enums.ListingStatus;
import com.rental.vehicle_service.enums.TransmissionType;
import com.rental.vehicle_service.enums.VehicleCategory;
import com.rental.vehicle_service.enums.VerificationStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;

public interface VehicleRepository extends JpaRepository<Vehicle, Long> {

    boolean existsByRegistrationNumber(String registrationNumber);

    // Used when an owner edits the registration number of an existing vehicle
    boolean existsByRegistrationNumberAndIdNot(String registrationNumber, Long id);

    Page<Vehicle> findByOwnerId(Long ownerId, Pageable pageable);

    Page<Vehicle> findByOwnerIdAndListingStatus(Long ownerId, ListingStatus listingStatus, Pageable pageable);

    Page<Vehicle> findByOwnerIdAndVerificationStatus(Long ownerId, VerificationStatus verificationStatus,
                                                     Pageable pageable);

    Page<Vehicle> findByOwnerIdAndListingStatusAndVerificationStatus(Long ownerId, ListingStatus listingStatus,
                                                                     VerificationStatus verificationStatus,
                                                                     Pageable pageable);

    Page<Vehicle> findByListingStatus(ListingStatus listingStatus, Pageable pageable);

    Page<Vehicle> findByVerificationStatus(VerificationStatus verificationStatus, Pageable pageable);

    Page<Vehicle> findByListingStatusAndVerificationStatus(ListingStatus listingStatus,
                                                           VerificationStatus verificationStatus,
                                                           Pageable pageable);

    @Query(
            value = """
                    select v from Vehicle v
                    left join VehiclePricing p on p.vehicle.id = v.id
                    left join EvSpecification ev on ev.vehicle.id = v.id
                    where v.verificationStatus = com.rental.vehicle_service.enums.VerificationStatus.APPROVED
                      and v.listingStatus = com.rental.vehicle_service.enums.ListingStatus.ACTIVE
                      and (:city is null or lower(v.city) like lower(concat('%', :city, '%')))
                      and (:area is null or lower(v.area) like lower(concat('%', :area, '%')))
                      and (:category is null or v.category = :category)
                      and (:brand is null or lower(v.brand) = lower(:brand))
                      and (:fuelType is null or v.fuelType = :fuelType)
                      and (:transmission is null or v.transmission = :transmission)
                      and (:minDailyPrice is null or p.dailyPrice >= :minDailyPrice)
                      and (:maxDailyPrice is null or p.dailyPrice <= :maxDailyPrice)
                      and (:electric is null
                           or (:electric = true and v.fuelType = com.rental.vehicle_service.enums.FuelType.ELECTRIC)
                           or (:electric = false and v.fuelType <> com.rental.vehicle_service.enums.FuelType.ELECTRIC))
                      and (:minRangeKm is null or ev.estimatedRangeKm >= :minRangeKm)
                    """,
            countQuery = """
                    select count(v) from Vehicle v
                    left join VehiclePricing p on p.vehicle.id = v.id
                    left join EvSpecification ev on ev.vehicle.id = v.id
                    where v.verificationStatus = com.rental.vehicle_service.enums.VerificationStatus.APPROVED
                      and v.listingStatus = com.rental.vehicle_service.enums.ListingStatus.ACTIVE
                      and (:city is null or lower(v.city) like lower(concat('%', :city, '%')))
                      and (:area is null or lower(v.area) like lower(concat('%', :area, '%')))
                      and (:category is null or v.category = :category)
                      and (:brand is null or lower(v.brand) = lower(:brand))
                      and (:fuelType is null or v.fuelType = :fuelType)
                      and (:transmission is null or v.transmission = :transmission)
                      and (:minDailyPrice is null or p.dailyPrice >= :minDailyPrice)
                      and (:maxDailyPrice is null or p.dailyPrice <= :maxDailyPrice)
                      and (:electric is null
                           or (:electric = true and v.fuelType = com.rental.vehicle_service.enums.FuelType.ELECTRIC)
                           or (:electric = false and v.fuelType <> com.rental.vehicle_service.enums.FuelType.ELECTRIC))
                      and (:minRangeKm is null or ev.estimatedRangeKm >= :minRangeKm)
                    """)
    Page<Vehicle> searchPublicVehicles(@Param("city") String city,
                                       @Param("area") String area,
                                       @Param("category") VehicleCategory category,
                                       @Param("brand") String brand,
                                       @Param("fuelType") FuelType fuelType,
                                       @Param("transmission") TransmissionType transmission,
                                       @Param("minDailyPrice") BigDecimal minDailyPrice,
                                       @Param("maxDailyPrice") BigDecimal maxDailyPrice,
                                       @Param("electric") Boolean electric,
                                       @Param("minRangeKm") Integer minRangeKm,
                                       Pageable pageable);
}