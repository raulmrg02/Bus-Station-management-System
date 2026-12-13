package com.example.busstationmanagementsystem.controller;

import com.example.busstationmanagementsystem.config.StorageSelection;
import com.example.busstationmanagementsystem.config.StorageType;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

@Controller
public class HelloController {

    private final StorageSelection storageSelection;

    public HelloController(StorageSelection storageSelection) {
        this.storageSelection = storageSelection;
    }

    @GetMapping("/")
    public String root() {
        return "redirect:/home";
    }

    @GetMapping("/home")
    public String home(Model model) {
        model.addAttribute("storageTypes", StorageType.values());
        model.addAttribute("selectedStorage", storageSelection.getSelected());
        return "home";
    }

    @PostMapping("/home/storage")
    public String selectStorage(@RequestParam StorageType storageType) {
        storageSelection.select(storageType);
        return "redirect:/home";
    }

    @GetMapping("/hello")
    @ResponseBody
    public String sayHello() {
        return "Die Anwendung funktioniert!";
    }
}