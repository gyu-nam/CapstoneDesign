package com.example.Cleanus.group;

import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/group")
public class GroupPasswordController {

    private final GroupRepository groupRepo;
    private final GroupService groupService;

    @GetMapping("/{groupId}/password/status")
    public ResponseEntity<?> status(@PathVariable Long groupId) {
        var g = groupRepo.findById(groupId).orElseThrow();
        boolean isSet = g.getPasswordHash() != null && !g.getPasswordHash().isBlank();
        return ResponseEntity.ok(Map.of("isSet", isSet));
    }

    @PostMapping("/{groupId}/password")
    public ResponseEntity<?> set(@PathVariable Long groupId,
                                 @RequestParam String newPassword,
                                 HttpSession session) {
        Long uid = (Long) session.getAttribute("loginUser");
        if (uid == null) return ResponseEntity.status(401).body("로그인 필요");
        try {
            groupService.changeGroupPassword(uid, groupId, newPassword);
            return ResponseEntity.ok(Map.of("message", "Ledger password set successfully"));
        } catch (AccessDeniedException ex) {
            return ResponseEntity.status(403).body("권한 없음");
        }
    }
}