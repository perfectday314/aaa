package com.campus.bike.controller;

import com.campus.bike.dto.BicycleDTO;
import com.campus.bike.entity.Bicycle;
import com.campus.bike.service.BicycleService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/bikes")
public class BicycleApiController {

    @Autowired
    private BicycleService bicycleService;

    @GetMapping("/with-location")
    public List<BicycleDTO> getAllBicyclesWithLocation() {
        List<Bicycle> bicycles = bicycleService.getAllBicyclesWithLocation();
        return bicycles.stream()
                .map(BicycleDTO::fromEntity)
                .collect(Collectors.toList());
    }

    @GetMapping("/available")
    public List<BicycleDTO> getAvailableBicycles() {
        List<Bicycle> bicycles = bicycleService.getAvailableBicycles();
        return bicycles.stream()
                .map(BicycleDTO::fromEntity)
                .collect(Collectors.toList());
    }

    @GetMapping("/{id}")
    public BicycleDTO getBicycleById(@PathVariable Long id) {
        Bicycle bicycle = bicycleService.getBicycleById(id)
                .orElseThrow(() -> new RuntimeException("车辆不存在"));
        return BicycleDTO.fromEntity(bicycle);
    }

    @GetMapping("/number/{bikeNumber}")
    public BicycleDTO getBicycleByNumber(@PathVariable String bikeNumber) {
        Bicycle bicycle = bicycleService.getBicycleByNumber(bikeNumber)
                .orElseThrow(() -> new RuntimeException("车辆不存在"));
        return BicycleDTO.fromEntity(bicycle);
    }

    @GetMapping("/status/{status}")
    public List<BicycleDTO> getBicyclesByStatus(@PathVariable String status) {
        try {
            Bicycle.BikeStatus bikeStatus = Bicycle.BikeStatus.valueOf(status.toUpperCase());
            List<Bicycle> bicycles = bicycleService.getAllBicyclesWithLocation().stream()
                    .filter(b -> b.getStatus() == bikeStatus)
                    .collect(Collectors.toList());
            return bicycles.stream()
                    .map(BicycleDTO::fromEntity)
                    .collect(Collectors.toList());
        } catch (IllegalArgumentException e) {
            throw new RuntimeException("无效的状态值");
        }
    }
}