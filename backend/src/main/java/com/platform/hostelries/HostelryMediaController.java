package com.platform.hostelries;

import com.platform.common.security.CurrentUser;
import com.platform.hostelries.dto.HostelryResponse;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/hostelries/me")
@PreAuthorize("hasRole('HOSTELER')")
public class HostelryMediaController {

    private final HostelryMediaService hostelryMediaService;
    private final CurrentUser currentUser;

    public HostelryMediaController(HostelryMediaService hostelryMediaService, CurrentUser currentUser) {
        this.hostelryMediaService = hostelryMediaService;
        this.currentUser = currentUser;
    }

    @PostMapping(value = "/avatar", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public HostelryResponse uploadAvatar(@RequestParam("file") MultipartFile file) {
        return hostelryMediaService.replaceAvatar(currentUser.requireUserId(), file);
    }

    @PostMapping(value = "/cover", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public HostelryResponse uploadCover(@RequestParam("file") MultipartFile file) {
        return hostelryMediaService.replaceCover(currentUser.requireUserId(), file);
    }

    @PostMapping(value = "/photos", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public HostelryResponse uploadPhoto(@RequestParam("file") MultipartFile file) {
        return hostelryMediaService.addPhoto(currentUser.requireUserId(), file);
    }

    @DeleteMapping("/photos/{photoId}")
    public HostelryResponse deletePhoto(@PathVariable UUID photoId) {
        return hostelryMediaService.deletePhoto(currentUser.requireUserId(), photoId);
    }

    @GetMapping("/media/avatar")
    public ResponseEntity<org.springframework.core.io.Resource> avatar() {
        return image(hostelryMediaService.avatarForOwner(currentUser.requireUserId()));
    }

    @GetMapping("/media/cover")
    public ResponseEntity<org.springframework.core.io.Resource> cover() {
        return image(hostelryMediaService.coverForOwner(currentUser.requireUserId()));
    }

    @GetMapping("/media/photos/{photoId}")
    public ResponseEntity<org.springframework.core.io.Resource> photo(@PathVariable UUID photoId) {
        return image(hostelryMediaService.photoForOwner(currentUser.requireUserId(), photoId));
    }

    private ResponseEntity<org.springframework.core.io.Resource> image(HostelryMediaService.ImageResource image) {
        return ResponseEntity.ok().contentType(image.mediaType()).body(image.resource());
    }
}
