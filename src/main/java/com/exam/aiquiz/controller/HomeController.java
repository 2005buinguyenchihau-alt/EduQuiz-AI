package com.exam.aiquiz.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

@Controller
public class HomeController {

    @GetMapping({"/", "/home"})
    public String home(Model model) {
        model.addAttribute("appName", "EduQuiz AI");
        model.addAttribute("appTagline", "Hệ thống số hóa ngân hàng câu hỏi & thi trực tuyến tích hợp AI");
        model.addAttribute("currentTime", LocalDateTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss dd/MM/yyyy")));
        model.addAttribute("systemStatus", "Hoạt động bình thường");
        return "index";
    }
}
