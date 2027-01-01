package com.beautician.beautician_backend.controller;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.beautician.beautician_backend.model.Beautician;
import com.beautician.beautician_backend.service.BeauticianService;
@RestController
@RequestMapping("/beauticians")
public class BeauticianController {
    private final BeauticianService beauticianService;

    public BeauticianController(BeauticianService beauticianService) {
        this.beauticianService = beauticianService;
    }
    @PostMapping
    public ResponseEntity<Beautician> addBeautician(
            @RequestBody Beautician beautician) {

        return ResponseEntity.ok(
                beauticianService.addBeautician(beautician));
    }
    @GetMapping
    public ResponseEntity<List<Beautician>> getAllBeauticians() {

        return ResponseEntity.ok(
                beauticianService.getAllBeauticians());
    }
    @GetMapping("/{id}")
    public ResponseEntity<Beautician> getBeauticianById(
            @PathVariable Long id) {

        Beautician beautician =
                beauticianService.getBeauticianById(id);

        if (beautician == null) {
            return ResponseEntity.notFound().build();
        }

        return ResponseEntity.ok(beautician);
    }
    @DeleteMapping("/{id}")
    public ResponseEntity<String> deleteBeautician(
            @PathVariable Long id) {

        beauticianService.deleteBeautician(id);

        return ResponseEntity.ok("Beautician deleted successfully");
    }
}
