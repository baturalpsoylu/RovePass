package com.rovepass.controller;

import com.rovepass.domain.Venue;
import com.rovepass.dto.VenueRequest;
import com.rovepass.dto.VenueResponse;
import com.rovepass.service.VenueService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;

@RestController
@RequestMapping("/venues")
@RequiredArgsConstructor
public class VenueController {
    private final VenueService venueService;

    @GetMapping("/{id}")
    public VenueResponse getVenue(@PathVariable Integer id) {
        return VenueResponse.from(venueService.getVenue(id));
    }

    @PostMapping
    public ResponseEntity<VenueResponse> createVenue(@RequestBody VenueRequest request) {
        Venue venue = new Venue();
        venue.setName(request.name());
        venue.setCity(request.city());
        venue.setCapacity(request.capacity());
        Venue saved = venueService.createVenue(venue);
        return ResponseEntity.created(URI.create("/venues/" + saved.getId()))
                .body(VenueResponse.from(saved));
    }

    @PutMapping("/{id}")
    public VenueResponse updateVenue(@PathVariable Integer id, @RequestBody VenueRequest request) {
        return VenueResponse.from(venueService.updateVenue(id, request.name(), request.city(),
                request.capacity()));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteVenue(@PathVariable Integer id) {
        venueService.deleteVenue(id);
        return ResponseEntity.noContent().build();
    }
}
