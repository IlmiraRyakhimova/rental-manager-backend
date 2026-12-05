package com.rental.geocoding.web;


import com.rental.geocoding.dto.AddressSuggestionDto;
import com.rental.geocoding.service.GeocodingService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/geocoding")
@RequiredArgsConstructor
public class GeocodingController {

    private final GeocodingService geocodingService;

    @GetMapping("/search")
    public ResponseEntity<List<AddressSuggestionDto>> searchAddress(@RequestParam String q) {
        List<AddressSuggestionDto> results = geocodingService.searchAddress(q);
        return ResponseEntity.ok(results);
    }


    @GetMapping("/reverse")
    public ResponseEntity<AddressSuggestionDto> reverseGeocode(
            @RequestParam Double lat,
            @RequestParam Double lon) {
        AddressSuggestionDto result = geocodingService.reverseGeocode(lat, lon);
        return result != null ? ResponseEntity.ok(result) : ResponseEntity.notFound().build();
    }


    @GetMapping("/coordinates")
    public ResponseEntity<AddressSuggestionDto> getCoordinates(@RequestParam String address) {
        AddressSuggestionDto result = geocodingService.getCoordinates(address);
        return result != null ? ResponseEntity.ok(result) : ResponseEntity.notFound().build();
    }


    @GetMapping("/validate")
    public ResponseEntity<Boolean> validateAddress(
            @RequestParam String country,
            @RequestParam String city,
            @RequestParam String street,
            @RequestParam String houseNumber) {
        boolean isValid = geocodingService.validateAddress(country, city, street, houseNumber);
        return ResponseEntity.ok(isValid);
    }
}

