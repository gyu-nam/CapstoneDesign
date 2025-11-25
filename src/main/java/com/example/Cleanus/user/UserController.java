package com.example.Cleanus.user;

import com.example.Cleanus.account.AccountRepository;
import com.example.Cleanus.account.AccountService;
import com.example.Cleanus.group.Group;
import com.example.Cleanus.group.GroupRepository;
import com.example.Cleanus.ledger.LedgerRepository;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/user")
public class UserController {

    private final UserRepository userRepo;
    private final GroupRepository groupRepo;
    private final LedgerRepository ledgerRepo;
    private final AccountRepository accountRepo;
    private final AccountService accountService;

    // 사용자 정보 조회
    @GetMapping("/info")
    public ResponseEntity<?> info(HttpSession session) {
        Long userId = (Long) session.getAttribute("loginUser");
        if (userId == null) {
            return ResponseEntity.status(401).body(Map.of(
                    "success", false,
                    "message", "로그인 필요"
            ));
        }

        User user = userRepo.findById(userId).orElseThrow();

        Long groupId = groupRepo.findByOwnerUserId(userId)
                .map(Group::getId)
                .orElse(null);

        return ResponseEntity.ok(Map.of(
                "id", user.getId(),
                "email", user.getEmail(),
                "group_id", groupId
        ));
    }

    // 회원탈퇴
    @PostMapping("/leave")
    public ResponseEntity<?> leave(HttpSession session) {
        Long uid = (Long) session.getAttribute("loginUser");
        if (uid == null) return ResponseEntity.status(401).body("로그인 필요");
        userRepo.deleteById(uid);
        session.invalidate();
        return ResponseEntity.ok("Permanently delete your account");
    }

    // 계좌정보 등록
    @PostMapping("/account-register")
    public ResponseEntity<?> registerAccount(@RequestParam String bank_name,
                                             @RequestParam String account_number,
                                             @RequestParam(required = false) String holder_name,
                                             HttpSession session) {
        Long uid = (Long) session.getAttribute("loginUser");
        if (uid == null) return ResponseEntity.status(401).body("로그인 필요");
        var ledger = ledgerRepo.findByGroup_OwnerUserId(uid)
                .orElseThrow(() -> new IllegalStateException("사용자 소유 그룹의 장부가 없습니다."));
        var acc = accountService.replaceForLedger(ledger.getId(), bank_name, account_number, holder_name);
        return ResponseEntity.ok(Map.of(
                "id", acc.getId(),
                "bank_name", acc.getBankName(),
                "account_last4", acc.getAccountLast4(),
                "holder_name", acc.getDisplayName(),
                "registered_at", acc.getCreatedAt()
        ));
    }

    // 계좌정보 조회
    @GetMapping("/account-check")
    public ResponseEntity<?> checkAccount(HttpSession session) {
        Long uid = (Long) session.getAttribute("loginUser");
        if (uid == null) return ResponseEntity.status(401).body("로그인 필요");
        var ledger = ledgerRepo.findByGroup_OwnerUserId(uid).orElse(null);
        if (ledger == null) return ResponseEntity.ok(Map.of());
        var acc = accountRepo.findByLedger_Id(ledger.getId()).orElse(null);
        if (acc == null) return ResponseEntity.ok(Map.of());
        return ResponseEntity.ok(Map.of(
                "id", acc.getId(),
                "bank_name", acc.getBankName(),
                "account_last4", acc.getAccountLast4(),
                "holder_name", acc.getDisplayName(),
                "registered_at", acc.getCreatedAt()
        ));
    }
}