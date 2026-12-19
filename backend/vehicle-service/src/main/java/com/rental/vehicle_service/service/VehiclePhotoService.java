package com.rental.vehicle_service.service;

import com.rental.vehicle_service.dto.response.PhotoResponse;
import com.rental.vehicle_service.dto.response.StoredFileResource;
import com.rental.vehicle_service.entity.Vehicle;
import com.rental.vehicle_service.entity.VehicleDamageRecord;
import com.rental.vehicle_service.entity.VehiclePhoto;
import com.rental.vehicle_service.enums.ListingStatus;
import com.rental.vehicle_service.enums.PhotoType;
import com.rental.vehicle_service.enums.VerificationStatus;
import com.rental.vehicle_service.exception.InvalidVehicleDataException;
import com.rental.vehicle_service.exception.InvalidVehicleStatusException;
import com.rental.vehicle_service.exception.ResourceNotFoundException;
import com.rental.vehicle_service.exception.UnauthorizedVehicleAccessException;
import com.rental.vehicle_service.exception.VehicleNotFoundException;
import com.rental.vehicle_service.repository.VehicleDamageRecordRepository;
import com.rental.vehicle_service.repository.VehiclePhotoRepository;
import com.rental.vehicle_service.repository.VehicleRepository;
import com.rental.vehicle_service.security.AuthenticatedUser;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Locale;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class VehiclePhotoService {

    private static final int MAX_PHOTOS_PER_VEHICLE = 15;
    private static final long MAX_PHOTO_BYTES = 10L * 1024 * 1024;
    private static final Set<String> ALLOWED_CONTENT_TYPES = Set.of("image/jpeg", "image/jpg", "image/png", "image/webp");

    private final VehicleRepository vehicleRepository;
    private final VehiclePhotoRepository vehiclePhotoRepository;
    private final VehicleDamageRecordRepository vehicleDamageRecordRepository;
    private final FileStorageService fileStorageService;
    private final IdentityVerificationService identityVerificationService;

    @Transactional
    public PhotoResponse uploadPhoto(AuthenticatedUser user,
                                     Long vehicleId,
                                     MultipartFile file,
                                     PhotoType photoType,
                                     boolean primaryPhoto,
                                     Long damageRecordId) {
        identityVerificationService.requireRole(user, "OWNER");
        Vehicle vehicle = findOwnedVehicle(user, vehicleId);

        if (vehicle.getListingStatus() == ListingStatus.ARCHIVED) {
            throw new InvalidVehicleStatusException("Photos cannot be added to an archived vehicle");
        }
        if (vehiclePhotoRepository.countByVehicleId(vehicleId) >= MAX_PHOTOS_PER_VEHICLE) {
            throw new InvalidVehicleDataException("A vehicle can have at most " + MAX_PHOTOS_PER_VEHICLE + " photos");
        }

        validateImageFile(file);

        PhotoType effectiveType = photoType == null ? PhotoType.EXTERIOR : photoType;
        VehicleDamageRecord damageRecord = null;
        if (effectiveType == PhotoType.DAMAGE) {
            if (primaryPhoto) {
                throw new InvalidVehicleDataException("A damage photo cannot be set as the primary photo");
            }
            if (damageRecordId != null) {
                damageRecord = vehicleDamageRecordRepository.findByIdAndVehicleId(damageRecordId, vehicleId)
                        .orElseThrow(() -> new ResourceNotFoundException(
                                "Damage record not found with id " + damageRecordId));
            }
        } else if (damageRecordId != null) {
            throw new InvalidVehicleDataException("Damage record ID is only allowed for DAMAGE photos");
        }

        boolean shouldBePrimary = false;
        if (effectiveType != PhotoType.DAMAGE) {
            boolean hasExistingPrimary = !vehiclePhotoRepository.findByVehicleIdAndPrimaryPhotoTrue(vehicleId).isEmpty();
            shouldBePrimary = primaryPhoto || !hasExistingPrimary;
            if (shouldBePrimary) {
                clearPrimaryPhoto(vehicleId);
            }
        }

        String storageKey = fileStorageService.store("photos/vehicle-" + vehicleId, file);

        VehiclePhoto photo = new VehiclePhoto();
        photo.setVehicle(vehicle);
        photo.setPhotoType(effectiveType);
        photo.setStorageKey(storageKey);
        photo.setOriginalFileName(cleanFileName(file.getOriginalFilename()));
        photo.setContentType(normalizeContentType(file.getContentType()));
        photo.setSizeBytes(file.getSize());
        photo.setPrimaryPhoto(shouldBePrimary);
        photo.setSortOrder((int) vehiclePhotoRepository.countByVehicleId(vehicleId) + 1);
        photo.setDamageRecord(damageRecord);

        VehiclePhoto saved = vehiclePhotoRepository.save(photo);
        return PhotoResponse.from(vehicleId, saved);
    }

    @Transactional(readOnly = true)
    public List<PhotoResponse> listOwnerPhotos(AuthenticatedUser user, Long vehicleId, boolean includeDamage) {
        findOwnedVehicle(user, vehicleId);
        return vehiclePhotoRepository.findByVehicleIdOrderBySortOrderAsc(vehicleId).stream()
                .filter(photo -> includeDamage || photo.getPhotoType() != PhotoType.DAMAGE)
                .map(photo -> PhotoResponse.from(vehicleId, photo))
                .toList();
    }

    @Transactional
    public PhotoResponse setPrimaryPhoto(AuthenticatedUser user, Long vehicleId, Long photoId) {
        identityVerificationService.requireRole(user, "OWNER");
        Vehicle vehicle = findOwnedVehicle(user, vehicleId);

        if (vehicle.getListingStatus() == ListingStatus.ARCHIVED) {
            throw new InvalidVehicleStatusException("An archived vehicle cannot be changed");
        }

        VehiclePhoto photo = vehiclePhotoRepository.findByIdAndVehicleId(photoId, vehicleId)
                .orElseThrow(() -> new ResourceNotFoundException("Photo not found with id " + photoId));

        if (photo.getPhotoType() == PhotoType.DAMAGE) {
            throw new InvalidVehicleDataException("A damage photo cannot be set as the primary photo");
        }

        clearPrimaryPhoto(vehicleId);
        photo.setPrimaryPhoto(true);
        return PhotoResponse.from(vehicleId, vehiclePhotoRepository.save(photo));
    }

    @Transactional
    public void deletePhoto(AuthenticatedUser user, Long vehicleId, Long photoId) {
        identityVerificationService.requireRole(user, "OWNER");
        Vehicle vehicle = findOwnedVehicle(user, vehicleId);

        if (vehicle.getListingStatus() == ListingStatus.ARCHIVED) {
            throw new InvalidVehicleStatusException("Photos cannot be deleted from an archived vehicle");
        }

        VehiclePhoto photo = vehiclePhotoRepository.findByIdAndVehicleId(photoId, vehicleId)
                .orElseThrow(() -> new ResourceNotFoundException("Photo not found with id " + photoId));

        boolean wasPrimary = photo.isPrimaryPhoto();
        String storageKey = photo.getStorageKey();

        vehiclePhotoRepository.delete(photo);
        fileStorageService.deleteQuietly(storageKey);

        if (wasPrimary) {
            List<VehiclePhoto> remaining = vehiclePhotoRepository.findByVehicleIdOrderBySortOrderAsc(vehicleId);
            for (VehiclePhoto next : remaining) {
                if (next.getPhotoType() != PhotoType.DAMAGE) {
                    next.setPrimaryPhoto(true);
                    vehiclePhotoRepository.save(next);
                    break;
                }
            }
        }
    }

    @Transactional(readOnly = true)
    public StoredFileResource loadOwnerPhotoFile(AuthenticatedUser user, Long vehicleId, Long photoId) {
        findOwnedVehicle(user, vehicleId);
        VehiclePhoto photo = vehiclePhotoRepository.findByIdAndVehicleId(photoId, vehicleId)
                .orElseThrow(() -> new ResourceNotFoundException("Photo not found with id " + photoId));
        Resource resource = fileStorageService.loadAsResource(photo.getStorageKey());
        return new StoredFileResource(resource, photo.getContentType(), photo.getOriginalFileName());
    }

    @Transactional(readOnly = true)
    public StoredFileResource loadAdminPhotoFile(Long vehicleId, Long photoId) {
        vehicleRepository.findById(vehicleId)
                .orElseThrow(() -> new VehicleNotFoundException(vehicleId));
        VehiclePhoto photo = vehiclePhotoRepository.findByIdAndVehicleId(photoId, vehicleId)
                .orElseThrow(() -> new ResourceNotFoundException("Photo not found with id " + photoId));
        Resource resource = fileStorageService.loadAsResource(photo.getStorageKey());
        return new StoredFileResource(resource, photo.getContentType(), photo.getOriginalFileName());
    }

    @Transactional(readOnly = true)
    public StoredFileResource loadPublicPhotoFile(Long vehicleId, Long photoId) {
        Vehicle vehicle = vehicleRepository.findById(vehicleId)
                .orElseThrow(() -> new VehicleNotFoundException(vehicleId));

        if (vehicle.getVerificationStatus() != VerificationStatus.APPROVED
                || vehicle.getListingStatus() != ListingStatus.ACTIVE) {
            throw new ResourceNotFoundException("Photo not found with id " + photoId);
        }

        VehiclePhoto photo = vehiclePhotoRepository.findByIdAndVehicleId(photoId, vehicleId)
                .orElseThrow(() -> new ResourceNotFoundException("Photo not found with id " + photoId));

        if (photo.getPhotoType() == PhotoType.DAMAGE) {
            throw new ResourceNotFoundException("Photo not found with id " + photoId);
        }

        Resource resource = fileStorageService.loadAsResource(photo.getStorageKey());
        return new StoredFileResource(resource, photo.getContentType(), photo.getOriginalFileName());
    }

    private Vehicle findOwnedVehicle(AuthenticatedUser user, Long vehicleId) {
        Vehicle vehicle = vehicleRepository.findById(vehicleId)
                .orElseThrow(() -> new VehicleNotFoundException(vehicleId));
        if (!vehicle.getOwnerId().equals(user.getUserId())) {
            throw new UnauthorizedVehicleAccessException("You do not own this vehicle");
        }
        return vehicle;
    }

    private void clearPrimaryPhoto(Long vehicleId) {
        List<VehiclePhoto> primaries = vehiclePhotoRepository.findByVehicleIdAndPrimaryPhotoTrue(vehicleId);
        for (VehiclePhoto existing : primaries) {
            existing.setPrimaryPhoto(false);
            vehiclePhotoRepository.save(existing);
        }
    }

    private void validateImageFile(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new InvalidVehicleDataException("Photo file is required");
        }
        if (file.getSize() > MAX_PHOTO_BYTES) {
            throw new InvalidVehicleDataException("Photo size cannot exceed 10 MB");
        }
        String contentType = normalizeContentType(file.getContentType());
        if (!ALLOWED_CONTENT_TYPES.contains(contentType)) {
            throw new InvalidVehicleDataException("Only JPEG, PNG and WebP images are allowed");
        }
    }

    private String normalizeContentType(String contentType) {
        if (contentType == null) {
            return "";
        }
        String normalized = contentType.trim().toLowerCase(Locale.ROOT);
        return "image/jpg".equals(normalized) ? "image/jpeg" : normalized;
    }

    private String cleanFileName(String originalName) {
        if (originalName == null || originalName.isBlank()) {
            return "photo.jpg";
        }
        return originalName.replaceAll("[^A-Za-z0-9._-]", "_");
    }
}
