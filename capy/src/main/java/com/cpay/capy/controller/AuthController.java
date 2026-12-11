
package com.cpay.capy.controller;

import com.cpay.capy.dto.RegisterRequest;
import com.cpay.capy.dto.LoginRequest;
import com.cpay.capy.dto.RegisterResponse;
import com.cpay.capy.dto.LoginResponse;
import com.cpay.capy.service.AuthService;

import org.springframework.web.bind.annotation.*;

import java.security.SecureRandom;
import java.util.UUID;
import java.util.Map;
import java.util.HashMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

@RestController
@RequestMapping("/api/auth")
@CrossOrigin(origins = "*")
public class AuthController {

    private final AuthService authService;

    private final ConcurrentMap<String, OtpData> otpStore =
            new ConcurrentHashMap<>();

    private final SecureRandom random = new SecureRandom();

    private static final long OTP_VALIDITY_MS = 5 * 60 * 1000;
    private static final int MAX_ATTEMPTS = 5;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    // MOBILE OTP SEND
    @PostMapping("/mobile-otp/send")
    public Map<String, Object> sendMobileOtp(
            @RequestBody Map<String, String> request) {

        String mobile = request.get("mobile");

        if (mobile == null || !mobile.matches("[0-9]{10}")) {
            return errorResponse(
                    "Enter valid 10-digit mobile number"
            );
        }

        return generateOtp(mobile, "MOBILE");
    }

    // MOBILE OTP VERIFY
    @PostMapping("/mobile-otp/verify")
    public Map<String, Object> verifyMobileOtp(
            @RequestBody Map<String, String> request) {

        return verifyOtp(request, "MOBILE");
    }

    // EMAIL OTP SEND
    @PostMapping("/email-otp/send")
    public Map<String, Object> sendEmailOtp(
            @RequestBody Map<String, String> request) {

        String email = request.get("email");

        if (email == null ||
                !email.matches("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+$")) {

            return errorResponse("Enter valid email address");
        }

        return generateOtp(email.trim().toLowerCase(), "EMAIL");
    }

    // EMAIL OTP VERIFY
    @PostMapping("/email-otp/verify")
    public Map<String, Object> verifyEmailOtp(
            @RequestBody Map<String, String> request) {

        return verifyOtp(request, "EMAIL");
    }

    // GENERATE OTP
    private Map<String, Object> generateOtp(
            String destination, String type) {

        String verificationId = UUID.randomUUID().toString();

        String otp = String.format(
                "%06d",
                random.nextInt(1000000)
        );

        long expiryTime = System.currentTimeMillis()
                + OTP_VALIDITY_MS;

        otpStore.put(
                verificationId,
                new OtpData(
                        destination,
                        otp,
                        type,
                        expiryTime
                )
        );

        // DEMO ONLY - NOT REAL SMS OR EMAIL
        System.out.println(
                "CPAY DEMO " + type + " OTP: " + otp
        );

        Map<String, Object> response = new HashMap<>();

        response.put("success", true);
        response.put("verificationId", verificationId);
        response.put("demoOtp", otp);
        response.put("message", "Demo OTP generated successfully");

        return response;
    }

    // COMMON OTP VERIFY
    private Map<String, Object> verifyOtp(
            Map<String, String> request,
            String expectedType) {

        if (request == null) {
            return verificationError("Invalid request");
        }

        String verificationId = request.get("verificationId");
        String otp = request.get("otp");
        String destination = request.get("destination");

        if (verificationId == null || otp == null) {
            return verificationError(
                    "Verification ID and OTP are required"
            );
        }

        OtpData data = otpStore.get(verificationId);

        if (data == null) {
            return verificationError(
                    "OTP not found or already used"
            );
        }

        if (!data.type.equals(expectedType)) {
            return verificationError("Invalid OTP type");
        }

        if (System.currentTimeMillis() > data.expiryTime) {
            otpStore.remove(verificationId);
            return verificationError("OTP expired");
        }

        if (destination != null &&
                !data.destination.equalsIgnoreCase(destination)) {

            return verificationError("Invalid destination");
        }

        if (data.attempts >= MAX_ATTEMPTS) {
            otpStore.remove(verificationId);
            return verificationError("Maximum OTP attempts exceeded");
        }

        if (!data.otp.equals(otp)) {
            data.attempts++;

            if (data.attempts >= MAX_ATTEMPTS) {
                otpStore.remove(verificationId);
            }

            return verificationError("Invalid OTP");
        }

        otpStore.remove(verificationId);

        Map<String, Object> response = new HashMap<>();

        response.put("success", true);
        response.put("verified", true);
        response.put("verificationId", verificationId);
        response.put("message", "OTP verified successfully");

        return response;
    }

    // REGISTER
    @PostMapping("/register")
    public RegisterResponse register(
            @RequestBody RegisterRequest request) {

        return authService.register(request);
    }

    // LOGIN
    @PostMapping("/login")
    public LoginResponse login(
            @RequestBody LoginRequest request) {

        return authService.login(request);
    }

    // TEST
    @GetMapping("/test")
    public String test() {
        return "CPAY Backend Connected Successfully!";
    }

    // ERROR RESPONSE
    private Map<String, Object> errorResponse(String message) {

        Map<String, Object> response = new HashMap<>();

        response.put("success", false);
        response.put("message", message);

        return response;
    }

    private Map<String, Object> verificationError(String message) {

        Map<String, Object> response = new HashMap<>();

        response.put("success", false);
        response.put("verified", false);
        response.put("message", message);

        return response;
    }

    // OTP DATA
    private static class OtpData {

        private final String destination;
        private final String otp;
        private final String type;
        private final long expiryTime;

        private int attempts = 0;

        private OtpData(
                String destination,
                String otp,
                String type,
                long expiryTime) {

            this.destination = destination;
            this.otp = otp;
            this.type = type;
            this.expiryTime = expiryTime;
        }
    }
}
