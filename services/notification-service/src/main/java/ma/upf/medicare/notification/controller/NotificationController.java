package ma.upf.medicare.notification.controller;

import ma.upf.medicare.notification.document.Notification;
import ma.upf.medicare.notification.service.NotificationService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/notifications")
public class NotificationController {

    private final NotificationService notificationService;

    public NotificationController(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @GetMapping
    public ResponseEntity<Page<Notification>> lister(@RequestHeader("X-User-Id") String userId, Pageable pageable) {
        return ResponseEntity.ok(notificationService.listerPourUtilisateur(userId, pageable));
    }

    @GetMapping("/non-lues")
    public ResponseEntity<List<Notification>> listerNonLues(@RequestHeader("X-User-Id") String userId, Pageable pageable) {
        return ResponseEntity.ok(
            notificationService.listerPourUtilisateur(userId, pageable).getContent().stream()
                .filter(n -> !n.isLue())
                .toList()
        );
    }

    @GetMapping("/non-lues/count")
    public ResponseEntity<Long> compterNonLues(@RequestHeader("X-User-Id") String userId) {
        return ResponseEntity.ok(notificationService.compterNonLues(userId));
    }

    @PatchMapping("/{id}/lue")
    public ResponseEntity<Notification> marquerLue(@PathVariable String id, @RequestHeader("X-User-Id") String userId) {
        return ResponseEntity.ok(notificationService.marquerLue(id, userId));
    }
}
