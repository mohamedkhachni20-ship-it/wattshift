package dev.mkhachni.wattshift;

import java.util.Map;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@SpringBootApplication
@RestController
public class WattShift {
    public static void main(String[] args) {
        SpringApplication.run(WattShift.class, args);
    }

    @PostMapping("/api/plan")
    Planner.Comparison optimize(@RequestBody Planner.Request request) {
        return Planner.compare(request);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    ResponseEntity<?> invalid(IllegalArgumentException exception) {
        return ResponseEntity.badRequest().body(Map.of("error", exception.getMessage()));
    }

    @ExceptionHandler(IllegalStateException.class)
    ResponseEntity<?> impossible(IllegalStateException exception) {
        return ResponseEntity.unprocessableEntity().body(Map.of("error", exception.getMessage()));
    }
}
