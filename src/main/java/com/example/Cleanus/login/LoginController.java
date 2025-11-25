package com.example.Cleanus.login;

import com.example.Cleanus.user.User;
import com.example.Cleanus.user.UserRepository;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.bcrypt.BCrypt;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class LoginController {
    private final UserRepository userRepository;

    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestParam String email,
                                   @RequestParam String password,
                                   HttpSession session) {
        var userOpt = userRepository.findByEmail(email);
        if (userOpt.isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of(
                    "success", false,
                    "message", "존재하지 않는 이메일입니다."
            ));
        }

        var user = userOpt.get();
        if (!BCrypt.checkpw(password, user.getPasswordHash())) {
            return ResponseEntity.badRequest().body(Map.of(
                    "success", false,
                    "message", "비밀번호가 일치하지 않습니다."
            ));
        }

        session.setAttribute("loginUser", user.getId());
        return ResponseEntity.ok(Map.of(
                "success", true,
                "userId", user.getId(),
                "message", "로그인 성공"
        ));
    }

    @GetMapping("/me")
    public ResponseEntity<?> me(HttpSession session) {
        Long userId = (Long) session.getAttribute("loginUser");
        if (userId == null) {
            return ResponseEntity.status(401).body(Map.of(
                    "success", false,
                    "loggedIn", false,
                    "message", "로그인 필요"
            ));
        }
        return ResponseEntity.ok(Map.of(
                "success", true,
                "loggedIn", true,
                "userId", userId
        ));
    }

    @PostMapping("/logout")
    public ResponseEntity<?> logout(HttpSession session) {
        session.invalidate();
        return ResponseEntity.ok(Map.of(
                "success", true,
                "message", "로그아웃 완료"
        ));
    }
}
