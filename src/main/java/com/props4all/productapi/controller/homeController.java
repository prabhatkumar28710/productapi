package com.props4all.productapi.controller;


import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class homeController {

    @PostMapping("/")
    public String home(){
        return "hellow";
    }
}
