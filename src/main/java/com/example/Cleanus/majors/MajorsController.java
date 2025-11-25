package com.example.Cleanus.majors;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.util.*;

@RestController
public class MajorsController {

    @GetMapping("/api/majors")
    public ResponseEntity<List<Map<String, String>>> getMajors() {
        try {
            Document doc = Jsoup.connect("https://www.pknu.ac.kr/main/23").get();
            Elements tables = doc.select("table.con03_sub_2");

            List<Map<String, String>> majors = new ArrayList<>();

            for (Element table : tables) {
                Element h4 = table.previousElementSibling();
                String collegeName = h4.select("a").text().trim();

                Elements rows = table.select("tbody tr");
                for (Element row : rows) {
                    Elements cols = row.select("td.search");
                    if (cols.size() >= 2) {
                        String deptName = cols.get(0).text().trim();
                        String majorName = cols.get(1).text().trim();

                        Map<String, String> map = new HashMap<>();
                        map.put("collegeName", collegeName != null ? collegeName : "");
                        map.put("departmentName", (deptName != null && !deptName.equals("-")) ? deptName : "");
                        map.put("majorName", (majorName != null && !majorName.equals("-")) ? majorName : "");
                        majors.add(map);
                    }
                }
            }

            if (!majors.isEmpty()) majors.remove(majors.size() - 1);

            return ResponseEntity.ok(majors);
        } catch (IOException e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Collections.emptyList());
        }
    }
}