package com.props4all.productapi.controller;

import com.props4all.productapi.dto.AuthRequest;
import com.props4all.productapi.dto.RegisterRequest;
import com.props4all.productapi.entity.RefreshToken;
import com.props4all.productapi.entity.RoleEntity;
import com.props4all.productapi.entity.User;
import com.props4all.productapi.repository.RefreshTokenRepository;
import com.props4all.productapi.repository.RoleRepository;
import com.props4all.productapi.repository.UserRepository;
import com.props4all.productapi.service.CustomUserDetailsService;
import com.props4all.productapi.util.JwtUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Map;

@RestController
@RequestMapping("/auth")
public class AuthController {

    @Autowired
    private AuthenticationManager authManager;

    @Autowired
    private JwtUtil jwtUtil;

    @Autowired
    private CustomUserDetailsService userService;

    @Autowired
    private RefreshTokenRepository refreshRepo;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @GetMapping("/helth")
    public String helthChack(){
        return "its Healthy";
    }

    @PostMapping("/register")
    public String register(@RequestBody RegisterRequest req) {

        // ✅ Check user exists
        if (userRepository.findByUsername(req.getUsername()).isPresent()) {
            throw new RuntimeException("Username already exists");
        }

        // ✅ Get role from DB
        RoleEntity role = roleRepository.findByName(req.getRole())
                .orElseThrow(() -> new RuntimeException("Role not found"));

        // ✅ Create user
        User user = new User();
        user.setUsername(req.getUsername());

        // 🔐 Encode password
        user.setPassword(passwordEncoder.encode(req.getPassword()));

        // 🔥 Assign role
        user.getRoles().add(role);

        userRepository.save(user);

        return "User registered successfully";
    }

    @PostMapping("/login")
    public Map<String, String> login(@RequestBody AuthRequest req) {
        authManager.authenticate(
                new UsernamePasswordAuthenticationToken(
                        req.getUsername(), req.getPassword()
                )
        );

        UserDetails userDetails = userService.loadUserByUsername(req.getUsername());

        String accessToken = jwtUtil.generateAccessToken(userDetails);
        String refreshToken = jwtUtil.generateRefreshToken(userDetails);


        User user = userRepository.findByUsername(req.getUsername())
                .orElseThrow(() -> new RuntimeException("User not found"));

        // Save refresh token
        RefreshToken rt = new RefreshToken();
        rt.setToken(refreshToken);
        rt.setUser(user);
        rt.setExpiryDate(Instant.now().plus(7, ChronoUnit.DAYS));

        refreshRepo.save(rt);

        return Map.of(
                "accessToken", accessToken,
                "refreshToken", refreshToken
        );
    }

    @PostMapping("/refresh")
    public Map<String, String> refresh(@RequestBody Map<String, String> req) {

        String refreshToken = req.get("refreshToken");

        RefreshToken stored = refreshRepo.findByToken(refreshToken)
                .orElseThrow(() -> new RuntimeException("Invalid refresh token"));

        if (stored.getExpiryDate().isBefore(Instant.now())) {
            throw new RuntimeException("Refresh token expired");
        }

        UserDetails user = userService.loadUserByUsername(
                stored.getUser().getUsername()
        );

        String newAccessToken = jwtUtil.generateAccessToken(user);

        return Map.of("accessToken", newAccessToken);
    }
}
