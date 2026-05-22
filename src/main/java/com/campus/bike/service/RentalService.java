package com.campus.bike.service;

import com.campus.bike.dao.BicycleRepository;
import com.campus.bike.dao.RentalRecordRepository;
import com.campus.bike.dao.UserRepository;
import com.campus.bike.entity.Bicycle;
import com.campus.bike.entity.RentalRecord;
import com.campus.bike.entity.User;
import com.campus.bike.util.MapUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
public class RentalService {

    @Autowired
    private RentalRecordRepository rentalRecordRepository;

    @Autowired
    private BicycleRepository bicycleRepository;

    @Autowired
    private UserRepository userRepository;

    @Transactional
    public RentalRecord rentBicycle(Long userId, Long bikeId, String startLocation) {
        System.out.println("=== 开始租车 ===");
        System.out.println("用户ID: " + userId);
        System.out.println("车辆ID: " + bikeId);
        System.out.println("位置: " + startLocation);

        // 检查用户是否存在
        User user = userRepository.findById(userId)
                .orElseThrow(() -> {
                    System.out.println("用户不存在: " + userId);
                    return new RuntimeException("用户不存在");
                });

        System.out.println("找到用户: " + user.getUsername());

        // 检查用户余额
        System.out.println("用户余额: " + user.getBalance());
        if (user.getBalance() < 5.0) {
            System.out.println("余额不足");
            throw new RuntimeException("余额不足，请先充值");
        }

        // 检查车辆是否存在且可用
        Bicycle bicycle = bicycleRepository.findById(bikeId)
                .orElseThrow(() -> {
                    System.out.println("车辆不存在: " + bikeId);
                    return new RuntimeException("车辆不存在");
                });

        System.out.println("找到车辆: " + bicycle.getBikeNumber());
        System.out.println("车辆状态: " + bicycle.getStatus());

        if (bicycle.getStatus() != Bicycle.BikeStatus.AVAILABLE) {
            System.out.println("车辆不可用，状态: " + bicycle.getStatus());
            throw new RuntimeException("车辆当前不可用");
        }

        // 检查用户是否有未完成的租赁
        Optional<RentalRecord> activeRental = rentalRecordRepository.findActiveRentalByUserId(userId);
        if (activeRental.isPresent()) {
            System.out.println("用户有未完成的租赁");
            throw new RuntimeException("您有未完成的租赁记录");
        }

        // 创建租赁记录
        RentalRecord record = new RentalRecord();
        record.setUser(user);
        record.setBicycle(bicycle);
        record.setStartTime(LocalDateTime.now());
        record.setStartLocation(startLocation);
        record.setStatus(RentalRecord.RentalStatus.ACTIVE);
        record.setPaymentStatus(RentalRecord.PaymentStatus.UNPAID);

        System.out.println("创建租赁记录");

        // 更新车辆状态
        bicycle.setStatus(Bicycle.BikeStatus.RENTED);
        bicycleRepository.save(bicycle);
        System.out.println("更新车辆状态为 RENTED");

        // 保存记录
        RentalRecord savedRecord = rentalRecordRepository.save(record);
        System.out.println("租赁记录已保存，ID: " + savedRecord.getId());
        System.out.println("=== 租车完成 ===");

        return savedRecord;
    }

    @Transactional
    public RentalRecord returnBicycle(Long rentalId, String endLocation) {
        RentalRecord record = rentalRecordRepository.findById(rentalId)
                .orElseThrow(() -> new RuntimeException("租赁记录不存在"));

        if (record.getStatus() != RentalRecord.RentalStatus.ACTIVE) {
            throw new RuntimeException("该租赁记录已结束");
        }

        // 设置结束时间
        record.setEndTime(LocalDateTime.now());
        record.setEndLocation(endLocation);

        // 计算租赁时长和费用
        Duration duration = Duration.between(record.getStartTime(), record.getEndTime());
        long minutes = duration.toMinutes();
        record.setDurationMinutes((int) minutes);
        Double fee = calculateFee(minutes, record.getBicycle().getHourlyRate());
        record.setFee(fee);

        // 更新记录状态
        record.setStatus(RentalRecord.RentalStatus.COMPLETED);

        // 更新车辆状态和位置
        Bicycle bicycle = record.getBicycle();
        bicycle.setStatus(Bicycle.BikeStatus.AVAILABLE);

        // 使用MapUtil根据地点获取坐标
        double[] coordinates = MapUtil.getCoordinates(endLocation);
        bicycle.setLatitude(coordinates[0]);
        bicycle.setLongitude(coordinates[1]);
        bicycle.setCurrentLocation(endLocation);

        bicycleRepository.save(bicycle);

        // 自动扣款（重要：在还车时自动扣款）
        autoDeductPayment(record.getId(), fee);

        return rentalRecordRepository.save(record);
    }

    @Transactional
    public void autoDeductPayment(Long rentalId, Double fee) {
        try {
            RentalRecord record = rentalRecordRepository.findById(rentalId)
                    .orElseThrow(() -> new RuntimeException("租赁记录不存在"));

            User user = record.getUser();

            System.out.println("=== 自动扣款开始 ===");
            System.out.println("用户: " + user.getUsername() + ", 余额: " + user.getBalance());
            System.out.println("扣款金额: " + fee);

            // 检查余额是否充足
            if (user.getBalance() < fee) {
                System.out.println("余额不足，扣款失败");
                // 设置支付状态为未支付（需要用户充值后支付）
                record.setPaymentStatus(RentalRecord.PaymentStatus.UNPAID);
            } else {
                // 扣款
                user.setBalance(user.getBalance() - fee);
                userRepository.save(user);

                // 更新支付状态
                record.setPaymentStatus(RentalRecord.PaymentStatus.PAID);
                System.out.println("扣款成功，新余额: " + user.getBalance());
            }

            rentalRecordRepository.save(record);
            System.out.println("=== 自动扣款结束 ===");

        } catch (Exception e) {
            System.err.println("自动扣款失败: " + e.getMessage());
            // 即使扣款失败，也继续执行，避免影响还车流程
        }
    }

    @Transactional
    public RentalRecord returnBicycle(Long rentalId, Double latitude, Double longitude, String endLocation) {
        RentalRecord record = rentalRecordRepository.findById(rentalId)
                .orElseThrow(() -> new RuntimeException("租赁记录不存在"));

        if (record.getStatus() != RentalRecord.RentalStatus.ACTIVE) {
            throw new RuntimeException("该租赁记录已结束");
        }

        // 设置结束时间
        record.setEndTime(LocalDateTime.now());
        record.setEndLocation(endLocation);

        // 计算租赁时长和费用
        Duration duration = Duration.between(record.getStartTime(), record.getEndTime());
        long minutes = duration.toMinutes();
        record.setDurationMinutes((int) minutes);
        record.setFee(calculateFee(minutes, record.getBicycle().getHourlyRate()));

        // 更新记录状态
        record.setStatus(RentalRecord.RentalStatus.COMPLETED);

        // 更新车辆状态和位置
        Bicycle bicycle = record.getBicycle();
        bicycle.setStatus(Bicycle.BikeStatus.AVAILABLE);

        // 如果提供了坐标就使用，否则根据地点生成
        if (latitude != null && longitude != null) {
            bicycle.setLatitude(latitude);
            bicycle.setLongitude(longitude);
        } else {
            double[] coordinates = MapUtil.getCoordinates(endLocation);
            bicycle.setLatitude(coordinates[0]);
            bicycle.setLongitude(coordinates[1]);
        }
        bicycle.setCurrentLocation(endLocation);

        bicycleRepository.save(bicycle);

        return rentalRecordRepository.save(record);
    }

    @Transactional
    public void processPayment(Long rentalId) {
        RentalRecord record = rentalRecordRepository.findById(rentalId)
                .orElseThrow(() -> new RuntimeException("租赁记录不存在"));

        if (record.getPaymentStatus() == RentalRecord.PaymentStatus.PAID) {
            throw new RuntimeException("该订单已支付");
        }

        User user = record.getUser();
        Double fee = record.getFee();

        if (fee == null) {
            throw new RuntimeException("费用未计算");
        }

        // 检查余额
        if (user.getBalance() < fee) {
            throw new RuntimeException("余额不足，请先充值");
        }

        // 扣款
        user.setBalance(user.getBalance() - fee);
        userRepository.save(user);

        // 更新支付状态
        record.setPaymentStatus(RentalRecord.PaymentStatus.PAID);
        rentalRecordRepository.save(record);
    }

    public List<RentalRecord> getUserRentalHistory(Long userId) {
        return rentalRecordRepository.findByUserIdOrderByCreateTimeDesc(userId);
    }

    public Optional<RentalRecord> getActiveRental(Long userId) {
        return rentalRecordRepository.findActiveRentalByUserId(userId);
    }

    private Double calculateFee(long minutes, Double hourlyRate) {
        // 计费规则：30分钟内1.5元，超过30分钟后按小时计费
        if (minutes <= 30) {
            return 1.5;
        } else {
            double hours = minutes / 60.0;
            return Math.ceil(hours) * hourlyRate;
        }
    }

    // 定时任务：检查超时租赁（修复toList()方法兼容问题）
    @Scheduled(fixedRate = 60000) // 每分钟执行一次
    @Transactional
    public void checkOverdueRentals() {
        LocalDateTime oneHourAgo = LocalDateTime.now().minusHours(1);
        // 核心修复：将 Stream.toList() 替换为 Collectors.toList()（兼容Java 8+）
        List<RentalRecord> activeRentals = rentalRecordRepository.findAll()
                .stream()
                .filter(r -> r.getStatus() == RentalRecord.RentalStatus.ACTIVE)
                .filter(r -> r.getStartTime().isBefore(oneHourAgo))
                .collect(Collectors.toList()); // 替换toList()为Collectors.toList()

        for (RentalRecord rental : activeRentals) {
            rental.setStatus(RentalRecord.RentalStatus.OVERDUE);
            rentalRecordRepository.save(rental);

            // 降低用户信用分
            User user = rental.getUser();
            user.setCreditScore(Math.max(0, user.getCreditScore() - 10));
            userRepository.save(user);
        }
    }
}