package com.enterprise.hrm.controller;

import com.enterprise.hrm.entity.Notification;
import com.enterprise.hrm.exception.ForbiddenException;
import com.enterprise.hrm.exception.ResourceNotFoundException;
import com.enterprise.hrm.repository.NotificationRepository;
import com.enterprise.hrm.security.SecurityUtils;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

    private final NotificationRepository notificationRepository;

    public NotificationController(NotificationRepository notificationRepository) {
        this.notificationRepository = notificationRepository;
    }

    @GetMapping
    public ResponseEntity<Page<Notification>> myNotifications(@PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(notificationRepository.findByEmployeeIdOrderByCreatedAtDesc(
                SecurityUtils.getCurrentEmployeeId(), pageable));
    }

    @GetMapping("/unread-count")
    public ResponseEntity<Map<String, Long>> unreadCount() {
        long count = notificationRepository.countByEmployeeIdAndReadFalse(SecurityUtils.getCurrentEmployeeId());
        return ResponseEntity.ok(Map.of("unreadCount", count));
    }

    @PatchMapping("/{id}/read")
    public ResponseEntity<Void> markRead(@PathVariable Long id) {
        Notification n = notificationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Notification not found."));
        if (!n.getEmployee().getId().equals(SecurityUtils.getCurrentEmployeeId())) {
            throw new ForbiddenException("Cannot modify another user's notification.");
        }
        n.setRead(true);
        notificationRepository.save(n);
        return ResponseEntity.noContent().build();
    }
}
