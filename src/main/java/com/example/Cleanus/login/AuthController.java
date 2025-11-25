package com.example.Cleanus.login;

import com.example.Cleanus.user.User;
import com.example.Cleanus.user.UserRepository;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.crypto.bcrypt.BCrypt;
import jakarta.validation.constraints.Email;

import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Map;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api")
public class AuthController {

    private final MailService mailService;
    private final UserRepository userRepository;

    private final SecureRandom rnd = new SecureRandom();

    @Value("${app.auth.code-exp-min:10}")
    private int codeExpMin;
    @Value("${app.auth.verified_window-min:10}")
    private int verifiedWindowMin;

    @PostMapping("/register")
    public ResponseEntity<?> register(@RequestParam @Email String email,
                                      @RequestParam String password,
                                      HttpSession session) {
        email = email.trim().toLowerCase();
        String vEmail = (String) session.getAttribute("verified_email");
        String vUntil = (String) session.getAttribute("verified_until");

        if (vEmail == null || vUntil == null || !vEmail.equalsIgnoreCase(email)) {
            return ResponseEntity.badRequest().body("이메일 인증이 필요합니다.");
        }
        if (Instant.now().isAfter(Instant.parse(vUntil))) {
            return ResponseEntity.badRequest().body("이메일 인증이 만료되었습니다.");
        }
        if (userRepository.existsByEmail(email)) {
            return ResponseEntity.badRequest().body("이미 가입된 이메일입니다.");
        }

        String hash = BCrypt.hashpw(password, BCrypt.gensalt());
        User user = User.builder()
                .email(email)
                .passwordHash(hash)
                .createdAt(Instant.now())
                .build();
        userRepository.save(user);

        session.removeAttribute("verified_email");
        session.removeAttribute("verified_until");

        return ResponseEntity.ok("회원가입이 완료되었습니다.");
    }

    @PostMapping("/email-verification/send")
    public ResponseEntity<?> sendCode(@RequestParam @Email String email, HttpSession session) {
        String code = String.format("%06d", rnd.nextInt(1_000_000));
        Instant expiresAt = Instant.now().plus(codeExpMin, ChronoUnit.MINUTES);

        session.setAttribute("signup_email", email);
        session.setAttribute("signup_code", code);
        session.setAttribute("signup_expires", expiresAt.toString());

        try {
            mailService.sendCodeMail(email, code, codeExpMin);
        } catch (Exception e) {
            return ResponseEntity.status(500).body("메일 발송 실패: " + e.getMessage());
        }
        return ResponseEntity.ok("인증코드를 전송완료했습니다.");
    }

    @PostMapping("/email-verification/verify")
    public ResponseEntity<?> verifyCode(@RequestParam @Email String email,
                                        @RequestParam String code,
                                        HttpSession session) {
        String sEmail = (String) session.getAttribute("signup_email");
        String sCode = (String) session.getAttribute("signup_code");
        String sExpires = (String) session.getAttribute("signup_expires");

        if (sEmail == null || sCode == null || sExpires == null) {
            return ResponseEntity.badRequest().body("인증코드가 발급되지 않았습니다.");
        }
        if (!sEmail.equalsIgnoreCase(email)) {
            return ResponseEntity.badRequest().body("이메일 불일치");
        }
        if (!sCode.equals(code)) {
            return ResponseEntity.badRequest().body("코드 불일치");
        }
        if (Instant.now().isAfter(Instant.parse(sExpires))) {
            return ResponseEntity.badRequest().body("코드 만료");
        }

        session.setAttribute("verified_email", email);
        session.setAttribute("verified_until",
                Instant.now().plus(verifiedWindowMin, ChronoUnit.MINUTES).toString());

        session.removeAttribute("signup_code");
        session.removeAttribute("signup_expires");

        return ResponseEntity.ok("이메일 인증이 완료되었습니다.");
    }

    @PostMapping("/password/reset-request")
    public ResponseEntity<?> resetRequest(@RequestParam String email, HttpSession session) {
        email = email.trim().toLowerCase();

        // 이메일 검증
        if (userRepository.findByEmail(email).isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of(
                    "success", false,
                    "message", "가입된 이메일이 아닙니다."
            ));
        }

        String code = String.format("%06d", rnd.nextInt(1_000_000));
        Instant expiresAt = Instant.now().plus(10, ChronoUnit.MINUTES);

        // ✅ 세션 키를 명확하게 관리
        session.setAttribute("reset_email", email);
        session.setAttribute("reset_code", code);
        session.setAttribute("reset_expires", expiresAt.toString());

        try {
            mailService.sendCodeMail(email, code, 10);
        } catch (Exception e) {
            return ResponseEntity.internalServerError().body(Map.of(
                    "success", false,
                    "message", "메일 발송 실패: " + e.getMessage()
            ));
        }

        return ResponseEntity.ok(Map.of(
                "success", true,
                "message", "Verification code sent for password reset"
        ));
    }

    @PostMapping("/password/reset")
    public ResponseEntity<?> reset(@RequestParam String email,
                                   @RequestParam String password,
                                   @RequestParam String code,
                                   HttpSession session) {

        email = email.trim().toLowerCase();

        String sEmail = (String) session.getAttribute("reset_email");
        String sCode  = (String) session.getAttribute("reset_code");
        String sExp   = (String) session.getAttribute("reset_expires");

        if (sEmail == null || sCode == null || sExp == null) {
            return ResponseEntity.badRequest().body(Map.of(
                    "success", false,
                    "message", "초기 인증이 필요합니다."
            ));
        }

        if (!sEmail.equalsIgnoreCase(email)) {
            return ResponseEntity.badRequest().body(Map.of("success", false, "message", "이메일 불일치"));
        }

        if (!sCode.equals(code)) {
            return ResponseEntity.badRequest().body(Map.of("success", false, "message", "인증코드 불일치"));
        }

        if (Instant.now().isAfter(Instant.parse(sExp))) {
            return ResponseEntity.badRequest().body(Map.of("success", false, "message", "인증코드 만료"));
        }

        var user = userRepository.findByEmail(email).orElseThrow();
        user.setPasswordHash(BCrypt.hashpw(password, BCrypt.gensalt()));
        userRepository.save(user);

        session.removeAttribute("reset_email");
        session.removeAttribute("reset_code");
        session.removeAttribute("reset_expires");

        return ResponseEntity.ok(Map.of(
                "success", true,
                "message", "Password reset successful"
        ));
    }
}
