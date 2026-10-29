package com.platform.hostelries;

import com.platform.common.api.DomainException;
import com.platform.common.storage.ImageStorageService;
import com.platform.hostelries.dto.HostelryResponse;
import com.platform.matching.MatchRepository;
import org.springframework.core.io.Resource;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.UUID;

@Service
public class HostelryMediaService {

    public static final int MAX_GALLERY = 6;

    private final HostelryService hostelryService;
    private final HostelryRepository hostelryRepository;
    private final HostelryPhotoRepository photoRepository;
    private final ImageStorageService imageStorageService;
    private final MatchRepository matchRepository;

    public HostelryMediaService(
            HostelryService hostelryService,
            HostelryRepository hostelryRepository,
            HostelryPhotoRepository photoRepository,
            ImageStorageService imageStorageService,
            MatchRepository matchRepository
    ) {
        this.hostelryService = hostelryService;
        this.hostelryRepository = hostelryRepository;
        this.photoRepository = photoRepository;
        this.imageStorageService = imageStorageService;
        this.matchRepository = matchRepository;
    }

    @Transactional
    public HostelryResponse replaceAvatar(UUID userId, MultipartFile file) {
        Hostelry hostelry = hostelryService.requireMine(userId);
        imageStorageService.deleteQuietly(hostelry.getAvatarStorageKey());
        hostelry.setAvatarStorageKey(imageStorageService.store(file).key());
        hostelryRepository.save(hostelry);
        return HostelryResponse.from(hostelry, hostelryService.photoIds(hostelry.getId()));
    }

    @Transactional
    public HostelryResponse replaceCover(UUID userId, MultipartFile file) {
        Hostelry hostelry = hostelryService.requireMine(userId);
        imageStorageService.deleteQuietly(hostelry.getCoverStorageKey());
        hostelry.setCoverStorageKey(imageStorageService.store(file).key());
        hostelryRepository.save(hostelry);
        return HostelryResponse.from(hostelry, hostelryService.photoIds(hostelry.getId()));
    }

    @Transactional
    public HostelryResponse addPhoto(UUID userId, MultipartFile file) {
        Hostelry hostelry = hostelryService.requireMine(userId);
        if (photoRepository.countByHostelryId(hostelry.getId()) >= MAX_GALLERY) {
            throw DomainException.unprocessable("GALLERY_FULL", "You can add up to 6 photos");
        }
        HostelryPhoto photo = new HostelryPhoto();
        photo.setHostelry(hostelry);
        photo.setStorageKey(imageStorageService.store(file).key());
        photo.setSortOrder((int) photoRepository.countByHostelryId(hostelry.getId()));
        photoRepository.save(photo);
        return HostelryResponse.from(hostelry, hostelryService.photoIds(hostelry.getId()));
    }

    @Transactional
    public HostelryResponse deletePhoto(UUID userId, UUID photoId) {
        Hostelry hostelry = hostelryService.requireMine(userId);
        HostelryPhoto photo = photoRepository.findByIdAndHostelryId(photoId, hostelry.getId())
                .orElseThrow(() -> DomainException.notFound("Photo not found"));
        imageStorageService.deleteQuietly(photo.getStorageKey());
        photoRepository.delete(photo);
        return HostelryResponse.from(hostelry, hostelryService.photoIds(hostelry.getId()));
    }

    @Transactional(readOnly = true)
    public ImageResource avatarForOwner(UUID userId) {
        return avatar(hostelryService.requireMine(userId));
    }

    @Transactional(readOnly = true)
    public ImageResource coverForOwner(UUID userId) {
        return cover(hostelryService.requireMine(userId));
    }

    @Transactional(readOnly = true)
    public ImageResource photoForOwner(UUID userId, UUID photoId) {
        Hostelry hostelry = hostelryService.requireMine(userId);
        return photo(hostelry, photoId);
    }

    @Transactional(readOnly = true)
    public ImageResource avatarForDistributor(UUID distributorUserId, UUID hostelryId) {
        Hostelry hostelry = requireMatchedHostelry(distributorUserId, hostelryId);
        return avatar(hostelry);
    }

    @Transactional(readOnly = true)
    public ImageResource coverForDistributor(UUID distributorUserId, UUID hostelryId) {
        Hostelry hostelry = requireMatchedHostelry(distributorUserId, hostelryId);
        return cover(hostelry);
    }

    @Transactional(readOnly = true)
    public ImageResource photoForDistributor(UUID distributorUserId, UUID hostelryId, UUID photoId) {
        Hostelry hostelry = requireMatchedHostelry(distributorUserId, hostelryId);
        return photo(hostelry, photoId);
    }

    private Hostelry requireMatchedHostelry(UUID distributorUserId, UUID hostelryId) {
        Hostelry hostelry = hostelryRepository.findById(hostelryId)
                .orElseThrow(() -> DomainException.notFound("Hostelry not found"));
        boolean allowed = matchRepository.findByHostelryIdOrderByCreatedAtDesc(hostelryId).stream()
                .anyMatch(match -> match.getDistributor().getUser().getId().equals(distributorUserId));
        if (!allowed) {
            throw DomainException.forbidden("Solo puedes ver fotos de negocios compatibles contigo");
        }
        return hostelry;
    }

    private ImageResource avatar(Hostelry hostelry) {
        if (!hostelry.hasAvatar()) {
            throw DomainException.notFound("No avatar uploaded");
        }
        return toResource(hostelry.getAvatarStorageKey());
    }

    private ImageResource cover(Hostelry hostelry) {
        if (!hostelry.hasCover()) {
            throw DomainException.notFound("No cover uploaded");
        }
        return toResource(hostelry.getCoverStorageKey());
    }

    private ImageResource photo(Hostelry hostelry, UUID photoId) {
        HostelryPhoto photo = photoRepository.findByIdAndHostelryId(photoId, hostelry.getId())
                .orElseThrow(() -> DomainException.notFound("Photo not found"));
        return toResource(photo.getStorageKey());
    }

    private ImageResource toResource(String key) {
        return new ImageResource(imageStorageService.load(key), imageStorageService.mediaType(key));
    }

    public record ImageResource(Resource resource, MediaType mediaType) {
    }
}
