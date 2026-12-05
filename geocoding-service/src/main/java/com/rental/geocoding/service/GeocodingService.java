package com.rental.geocoding.service;


import com.rental.geocoding.dto.AddressSuggestionDto;
import com.rental.geocoding.dto.GeocodingResponseDto;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import io.netty.resolver.DefaultAddressResolverGroup;
import org.springframework.http.client.reactive.ReactorClientHttpConnector;
import reactor.netty.http.client.HttpClient;
import java.time.Duration;
import java.util.List;
import java.util.stream.Collectors;


@Slf4j
@Service
public class GeocodingService {

    private final WebClient webClient;

    @Value("${geocoding.nominatim.language:en}")
    private String language;

    @Value("${geocoding.nominatim.user-agent:RentalManagerApp/1.0}")
    private String userAgent;

    public GeocodingService(WebClient.Builder webClientBuilder, @Value("${geocoding.nominatim.url}") String nominatimUrl) {
        HttpClient httpClient = HttpClient.create()
                .resolver(DefaultAddressResolverGroup.INSTANCE);

        this.webClient = webClientBuilder
                .baseUrl(nominatimUrl)
                .clientConnector(new ReactorClientHttpConnector(httpClient))
                .build();
    }


    public List<AddressSuggestionDto> searchAddress(String query) {
        if (query == null || query.trim().isEmpty()) {
            return List.of();
        }

        try {
            List<GeocodingResponseDto> results = webClient.get()
                    .uri(uriBuilder -> uriBuilder
                            .path("/search")
                            .queryParam("q", query)
                            .queryParam("format", "json")
                            .queryParam("addressdetails", "1")
                            .queryParam("limit", "10")
                            .queryParam("accept-language", language)
                            .build())
                    .header("User-Agent", userAgent)
                    .retrieve()
                    .bodyToMono(new ParameterizedTypeReference<List<GeocodingResponseDto>>() {})
                    .timeout(Duration.ofSeconds(5))
                    .onErrorResume(e -> {
                        log.error("Error searching address: {}", e.getMessage());
                        return Mono.just(List.of());
                    })
                    .block();

            if (results == null) {
                return List.of();
            }

            return results.stream()
                    .map(this::mapToSuggestion)
                    .collect(Collectors.toList());

        } catch (Exception e) {
            log.error("Error during geocoding search", e);
            return List.of();
        }
    }


    public AddressSuggestionDto reverseGeocode(Double latitude, Double longitude) {
        if (latitude == null || longitude == null) {
            return null;
        }

        try {
            GeocodingResponseDto result = webClient.get()
                    .uri(uriBuilder -> uriBuilder
                            .path("/reverse")
                            .queryParam("lat", latitude)
                            .queryParam("lon", longitude)
                            .queryParam("format", "json")
                            .queryParam("addressdetails", "1")
                            .queryParam("accept-language", language)
                            .build())
                    .header("User-Agent", userAgent)
                    .retrieve()
                    .bodyToMono(GeocodingResponseDto.class)
                    .timeout(Duration.ofSeconds(5))
                    .onErrorResume(e -> {
                        log.error("Error in reverse geocoding: {}", e.getMessage());
                        return Mono.empty();
                    })
                    .block();

            return result != null ? mapToSuggestion(result) : null;

        } catch (Exception e) {
            log.error("Error during reverse geocoding", e);
            return null;
        }
    }


    public AddressSuggestionDto getCoordinates(String address) {
        List<AddressSuggestionDto> results = searchAddress(address);
        return results.isEmpty() ? null : results.get(0);
    }


    public boolean validateAddress(String country, String city, String street, String houseNumber) {
        String query = String.format("%s, %s, %s %s", country, city, street, houseNumber);
        List<AddressSuggestionDto> results = searchAddress(query);
        return !results.isEmpty();
    }


    private AddressSuggestionDto mapToSuggestion(GeocodingResponseDto response) {
        AddressSuggestionDto suggestion = new AddressSuggestionDto();
        suggestion.setDisplayName(response.getDisplayName());
        suggestion.setPlaceId(response.getPlaceId() != null ? response.getPlaceId().toString() : null);

        if (response.getLat() != null && response.getLon() != null) {
            try {
                suggestion.setLatitude(Double.parseDouble(response.getLat()));
                suggestion.setLongitude(Double.parseDouble(response.getLon()));
            } catch (NumberFormatException e) {
                log.warn("Invalid coordinates: lat={}, lon={}", response.getLat(), response.getLon());
            }
        }

        if (response.getAddress() != null) {
            GeocodingResponseDto.AddressDetails addr = response.getAddress();
            suggestion.setCountry(addr.getCountry());

            String city = addr.getCity();
            if (city == null) city = addr.getTown();
            if (city == null) city = addr.getVillage();
            suggestion.setCity(city);

            suggestion.setStreet(addr.getRoad());
            suggestion.setHouseNumber(addr.getHouseNumber());
            suggestion.setPostalCode(addr.getPostcode());
        }

        return suggestion;
    }
}

