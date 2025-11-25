package com.example.Cleanus.ledger;

import com.example.Cleanus.group.GroupRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/ledgers")
public class LedgerController {

    private final LedgerRepository ledgerRepo;
    private final GroupRepository groupRepo;

    @GetMapping
    public ResponseEntity<?> list() {
        var ledgers = ledgerRepo.findAll();
        List<Map<String, Object>> out = new ArrayList<>();
        for (var l : ledgers) {
            var g = l.getGroup();
            out.add(Map.of(
                    "id", l.getId(),
                    "groupId", g.getId(),
                    "groupName", g.getName(),
                    "ownerUserId", g.getOwnerUserId()
            ));
        }
        return ResponseEntity.ok(out);
    }

    @GetMapping("/search")
    public ResponseEntity<?> search(@RequestParam("query") String q) {
        var groups = groupRepo.findByNameContainingIgnoreCase(q);
        List<Map<String, Object>> out = new ArrayList<>();
        for (var g : groups) {
            var l = g.getLedger();
            if (l != null) {
                out.add(Map.of(
                        "id", l.getId(),
                        "groupId", g.getId(),
                        "groupName", g.getName(),
                        "ownerUserId", g.getOwnerUserId()
                ));
            }
        }
        return ResponseEntity.ok(out);
    }
}