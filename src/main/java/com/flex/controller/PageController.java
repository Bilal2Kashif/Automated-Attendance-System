package com.flex.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * Serves the two HTML entry points.
 * Spring Boot's static resource handler (classpath:/static/) serves
 * the actual HTML files; this controller just maps the clean URLs.
 */
@Controller
public class PageController {

    @GetMapping("/teacher")
    public String teacherDashboard() {
        return "forward:/teacher.html";
    }

    @GetMapping("/student")
    public String studentInterface() {
        return "forward:/student.html";
    }
}