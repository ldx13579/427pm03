package com.movie.controller;

import com.movie.service.StatsService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/stats")
@CrossOrigin(origins = "*", maxAge = 3600)
public class StatsController {

    @Autowired
    private StatsService statsService;

    @GetMapping("/movie/{movieId}")
    public ResponseEntity<Map<String, Object>> getMovieStats(@PathVariable Long movieId) {
        Map<String, Object> stats = statsService.getMovieStats(movieId);
        return ResponseEntity.ok(stats);
    }

    @GetMapping("/overall")
    public ResponseEntity<Map<String, Object>> getOverallStats() {
        Map<String, Object> stats = statsService.getOverallStats();
        return ResponseEntity.ok(stats);
    }
}
