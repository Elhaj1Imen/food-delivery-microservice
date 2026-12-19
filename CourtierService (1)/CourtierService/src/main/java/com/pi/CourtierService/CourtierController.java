package com.pi.CourtierService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/courtiers")
@RequiredArgsConstructor
public class CourtierController {

    private final CourtierService courtierService;

    @PostMapping
    public ResponseEntity<Courtier> createCourtier(@Valid @RequestBody Courtier courtier) {
        return ResponseEntity.status(HttpStatus.CREATED).body(courtierService.createCourtier(courtier));
    }

    @GetMapping
    public List<Courtier> getAll(@RequestParam(required = false) Boolean disponible) {
        return courtierService.findAll(disponible);
    }

    @GetMapping("/{cin}")
    public Courtier getCourtier(@PathVariable String cin) {
        return courtierService.findByCin(cin);
    }

    @PutMapping("/{cin}")
    public Courtier updateCourtier(@PathVariable String cin, @Valid @RequestBody Courtier courtier) {
        return courtierService.updateCourtier(cin, courtier);
    }

    @PutMapping("/{cin}/location")
    public Courtier updateLocation(@PathVariable String cin, @Valid @RequestBody Location location) {
        return courtierService.updateLocation(cin, location);
    }

    @PutMapping("/{cin}/availability")
    public Courtier setAvailability(@PathVariable String cin, @RequestParam boolean disponible) {
        return courtierService.setAvailability(cin, disponible);
    }

    @DeleteMapping("/{cin}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteCourtier(@PathVariable String cin) {
        courtierService.deleteCourtier(cin);
    }
}
