package com.campus.bike.service;

import com.campus.bike.dao.BicycleRepository;
import com.campus.bike.entity.Bicycle;
import com.campus.bike.util.MapUtil;
import com.campus.bike.util.QRCodeUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
public class BicycleService {

    @Autowired
    private BicycleRepository bicycleRepository;

    @Value("${file.upload-dir:uploads}")
    private String uploadDir;

    public List<Bicycle> getAllBicycles() {
        return bicycleRepository.findAll();
    }

    public List<Bicycle> getAvailableBicycles() {
        return bicycleRepository.findByStatus(Bicycle.BikeStatus.AVAILABLE);
    }

    public List<Bicycle> getAllBicyclesWithLocation() {
        return bicycleRepository.findAllWithLocation();
    }

    public Optional<Bicycle> getBicycleById(Long id) {
        return bicycleRepository.findById(id);
    }

    public Optional<Bicycle> getBicycleByNumber(String bikeNumber) {
        return bicycleRepository.findByBikeNumber(bikeNumber);
    }

    @Transactional
    public Bicycle addBicycle(Bicycle bicycle) throws IOException {
        // 检查车辆编号是否重复
        if (bicycleRepository.existsByBikeNumber(bicycle.getBikeNumber())) {
            throw new RuntimeException("车辆编号已存在");
        }

        // 如果没有坐标，根据地点生成坐标
        if (bicycle.getLatitude() == null || bicycle.getLongitude() == null) {
            double[] coordinates = MapUtil.getCoordinates(bicycle.getCurrentLocation());
            bicycle.setLatitude(coordinates[0]);
            bicycle.setLongitude(coordinates[1]);
        }

        // 生成二维码
        String qrContent = String.format("BIKE:%s:%s",
                bicycle.getBikeNumber(), bicycle.getType());
        String qrCodePath = generateQRCode(qrContent, bicycle.getBikeNumber());
        bicycle.setQrCodeUrl("/uploads/qrcodes/" + bicycle.getBikeNumber() + ".png");

        return bicycleRepository.save(bicycle);
    }

    @Transactional
    public Bicycle updateBicycle(Bicycle bicycle) {
        return bicycleRepository.save(bicycle);
    }

    @Transactional
    public void deleteBicycle(Long id) {
        bicycleRepository.deleteById(id);
    }

    @Transactional
    public void updateBicycleStatus(Long id, Bicycle.BikeStatus status) {
        Bicycle bicycle = bicycleRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("车辆不存在"));
        bicycle.setStatus(status);
        bicycleRepository.save(bicycle);
    }

    @Transactional
    public void updateBicycleLocation(Long id, String location) {
        Bicycle bicycle = bicycleRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("车辆不存在"));

        // 根据地点名称获取坐标
        double[] coordinates = MapUtil.getCoordinates(location);
        bicycle.setLatitude(coordinates[0]);
        bicycle.setLongitude(coordinates[1]);
        bicycle.setCurrentLocation(location);
        bicycleRepository.save(bicycle);
    }

    @Transactional
    public void updateBicycleLocation(Long id, Double latitude, Double longitude, String location) {
        Bicycle bicycle = bicycleRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("车辆不存在"));

        // 如果提供了坐标就使用，否则根据地点生成
        if (latitude != null && longitude != null) {
            bicycle.setLatitude(latitude);
            bicycle.setLongitude(longitude);
        } else {
            double[] coordinates = MapUtil.getCoordinates(location);
            bicycle.setLatitude(coordinates[0]);
            bicycle.setLongitude(coordinates[1]);
        }
        bicycle.setCurrentLocation(location);
        bicycleRepository.save(bicycle);
    }

    private String generateQRCode(String content, String bikeNumber) throws IOException {
        // 创建目录
        Path qrCodeDir = Paths.get(uploadDir + "/qrcodes");
        if (!Files.exists(qrCodeDir)) {
            Files.createDirectories(qrCodeDir);
        }

        // 生成二维码文件路径
        String fileName = bikeNumber + ".png";
        Path filePath = qrCodeDir.resolve(fileName);

        // 生成二维码
        QRCodeUtil.generateQRCodeImage(content, 350, 350, filePath.toString());

        return filePath.toString();
    }

    public String saveImage(MultipartFile file) throws IOException {
        // 创建目录
        Path uploadPath = Paths.get(uploadDir + "/images");
        if (!Files.exists(uploadPath)) {
            Files.createDirectories(uploadPath);
        }

        // 生成文件名
        String fileName = UUID.randomUUID().toString() + "_" + file.getOriginalFilename();
        Path filePath = uploadPath.resolve(fileName);

        // 保存文件
        Files.copy(file.getInputStream(), filePath);

        return "/uploads/images/" + fileName;
    }

    @Transactional
    public void rentBicycle(Long userId, Long bikeId, String location) {
        Bicycle bicycle = bicycleRepository.findById(bikeId)
                .orElseThrow(() -> new RuntimeException("车辆不存在"));

        if (bicycle.getStatus() != Bicycle.BikeStatus.AVAILABLE) {
            throw new RuntimeException("车辆当前不可租用");
        }

        // 更新车辆状态为已租用
        bicycle.setStatus(Bicycle.BikeStatus.RENTED);
        bicycle.setCurrentLocation(location);
        // 可以添加租用记录到数据库，这里需要创建租用记录表
        // rentalService.createRentalRecord(userId, bikeId);

        bicycleRepository.save(bicycle);
    }
}