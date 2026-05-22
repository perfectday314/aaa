package com.campus.bike.controller;

import com.campus.bike.entity.User;
import com.campus.bike.entity.RentalRecord;
import com.campus.bike.service.UserService;
import com.campus.bike.service.RentalService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpSession;
import java.util.List;

@Controller
@RequestMapping("/user")
public class UserController {

    @Autowired
    private UserService userService;

    @Autowired
    private RentalService rentalService;

    @GetMapping("/register")
    public String registerPage() {
        return "user/register";
    }

    @PostMapping("/register")
    public String register(User user, Model model) {
        try {
            userService.register(user);
            model.addAttribute("success", "注册成功，请登录");
            return "user/login";
        } catch (RuntimeException e) {
            model.addAttribute("error", e.getMessage());
            return "user/register";
        }
    }

    @GetMapping("/login")
    public String loginPage() {
        return "user/login";
    }

    @PostMapping("/login")
    public String login(String studentId, String password,
                        HttpSession session, Model model) {
        try {
            User user = userService.login(studentId, password);
            session.setAttribute("user", user);
            return "redirect:/";
        } catch (RuntimeException e) {
            model.addAttribute("error", e.getMessage());
            return "user/login";
        }
    }

    @GetMapping("/logout")
    public String logout(HttpSession session) {
        session.invalidate();
        return "redirect:/user/login";
    }

    @GetMapping("/profile")
    public String profile(HttpSession session, Model model) {
        // 检查用户是否登录
        User sessionUser = (User) session.getAttribute("user");
        if (sessionUser == null) {
            return "redirect:/user/login";
        }

        try {
            // 从数据库获取最新的用户信息
            User user = userService.getUserById(sessionUser.getId())
                    .orElseThrow(() -> new RuntimeException("用户不存在"));

            // 更新session中的用户信息
            session.setAttribute("user", user);

            // 添加到model供模板使用
            model.addAttribute("user", user);

            // 尝试获取租赁统计（如果RentalService可用）
            try {
                List<RentalRecord> records = rentalService.getUserRentalHistory(user.getId());
                int totalRentals = records.size();
                double totalExpense = 0.0;

                for (RentalRecord record : records) {
                    if (record.getFee() != null) {
                        totalExpense += record.getFee();
                    }
                }

                model.addAttribute("totalRentals", totalRentals);
                model.addAttribute("totalExpense", String.format("%.2f", totalExpense));

                // 检查是否有活跃的租赁
                rentalService.getActiveRental(user.getId()).ifPresent(activeRental -> {
                    model.addAttribute("hasActiveRental", true);
                    model.addAttribute("activeRental", activeRental);
                });

            } catch (Exception e) {
                // 如果RentalService不可用，设置默认值
                model.addAttribute("totalRentals", 0);
                model.addAttribute("totalExpense", "0.00");
                model.addAttribute("hasActiveRental", false);
            }

        } catch (Exception e) {
            model.addAttribute("error", "获取用户信息失败: " + e.getMessage());
            return "user/login";
        }

        return "user/profile";
    }

    @PostMapping("/recharge")
    public String recharge(@RequestParam Double amount,
                           HttpSession session, Model model) {
        User user = (User) session.getAttribute("user");
        if (user == null) {
            return "redirect:/user/login";
        }

        try {
            if (amount == null || amount < 10) {
                throw new RuntimeException("充值金额不能少于10元");
            }

            userService.recharge(user.getId(), amount);

            // 重新加载用户信息
            User updatedUser = userService.getUserById(user.getId())
                    .orElseThrow(() -> new RuntimeException("用户不存在"));
            session.setAttribute("user", updatedUser);

            model.addAttribute("success", "成功充值 ¥" + amount);
            model.addAttribute("user", updatedUser);

        } catch (RuntimeException e) {
            model.addAttribute("error", e.getMessage());
        }

        return "user/profile";
    }

    // 添加一个测试用的profile-simple页面
    @GetMapping("/profile-simple")
    public String profileSimple(HttpSession session, Model model) {
        User user = (User) session.getAttribute("user");
        if (user == null) {
            return "redirect:/user/login";
        }

        // 只传递user对象
        model.addAttribute("user", user);
        return "user/profile-simple";
    }
}