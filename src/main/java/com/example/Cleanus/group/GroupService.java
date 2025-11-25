package com.example.Cleanus.group;

import com.example.Cleanus.ledger.Ledger;
import com.example.Cleanus.ledger.LedgerRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.HexFormat;

@Service
@RequiredArgsConstructor
public class GroupService {

    private static final String SHA256_PREFIX = "sha256:";

    private final GroupRepository groupRepository;
    private final LedgerRepository ledgerRepository;
    private final PasswordEncoder passwordEncoder;

    @Transactional
    public Group createGroup(Long ownerUserId, String name, String rawPassword) {
        validatePasswordPolicy(rawPassword);
        if (groupRepository.existsByName(name)) {
            throw new IllegalStateException("이미 존재하는 그룹명입니다.");
        }

        Group group = Group.builder()
                .name(name)
                .ownerUserId(ownerUserId)
                .passwordHash(passwordEncoder.encode(rawPassword)) // BCrypt
                .createdAt(Instant.now())
                .build();

        Group saved = groupRepository.save(group);

        Ledger ledger = Ledger.builder()
                .group(saved)
                .name(name + "의 장부")
                .createdAt(Instant.now())
                .build();
        ledgerRepository.save(ledger);

        saved.setLedger(ledger);
        return saved;
    }

    @Transactional(readOnly = true)
    public Group getGroup(Long groupId) {
        return groupRepository.findById(groupId)
                .orElseThrow(() -> new IllegalArgumentException("해당 그룹을 찾을 수 없습니다."));
    }

    @Transactional
    public void changeGroupPassword(Long requesterUserId, Long groupId, String newRawPassword) {
        validatePasswordPolicy(newRawPassword);

        Group group = groupRepository.findById(groupId)
                .orElseThrow(() -> new IllegalArgumentException("해당 그룹을 찾을 수 없습니다."));

        // 오너만 변경 가능
        if (!group.getOwnerUserId().equals(requesterUserId)) {
            throw new SecurityException("비밀번호 변경 권한이 없습니다.");
        }

        group.setPasswordHash(passwordEncoder.encode(newRawPassword)); // BCrypt
        group.setUpdatedAt(Instant.now());
        // JPA dirty checking으로 저장
    }

    @Transactional(readOnly = true)
    public boolean verifyGroupPassword(Long groupId, String rawPassword) {
        Group group = groupRepository.findById(groupId)
                .orElseThrow(() -> new IllegalArgumentException("해당 그룹을 찾을 수 없습니다."));

        String stored = group.getPasswordHash();
        if (!StringUtils.hasText(stored)) return false;

        // 레거시 sha256 호환 검증
        if (stored.startsWith(SHA256_PREFIX)) {
            return matchesLegacySha256(rawPassword, stored);
        }

        // 기본: BCrypt
        return passwordEncoder.matches(rawPassword, stored);
    }

    @Transactional(readOnly = true)
    public boolean isPasswordSet(Long groupId) {
        Group g = groupRepository.findById(groupId)
                .orElseThrow(() -> new IllegalArgumentException("해당 그룹을 찾을 수 없습니다."));
        String h = g.getPasswordHash();
        return h != null && !h.isBlank();
    }

    private void validatePasswordPolicy(String raw) {
        if (!StringUtils.hasText(raw)) throw new IllegalArgumentException("비밀번호를 입력하세요.");
        if (raw.length() < 6) throw new IllegalArgumentException("비밀번호는 최소 6자 이상이어야 합니다.");
        // 필요 시: 대/소문자, 숫자/특수문자 조합 등 추가
    }

    /** 레거시 sha256: 저장 포맷 "sha256:<hex>" */
    private boolean matchesLegacySha256(String raw, String stored) {
        String hex = stored.substring(SHA256_PREFIX.length());
        String calc = sha256Hex(raw);
        return hex.equalsIgnoreCase(calc);
    }

    private String sha256Hex(String raw) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] out = md.digest(raw.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(out);
        } catch (Exception e) {
            throw new RuntimeException("Password hashing failed", e);
        }
    }
}