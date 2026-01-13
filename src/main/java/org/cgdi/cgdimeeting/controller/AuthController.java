package org.cgdi.cgdimeeting.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.cgdi.cgdimeeting.dto.*;
import org.cgdi.cgdimeeting.service.RsaKeyService;
import org.cgdi.cgdimeeting.service.UserService;
import org.cgdi.cgdimeeting.util.RsaUtil;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
@Slf4j
@CrossOrigin(origins = "*")
public class AuthController {

    private final UserService userService;
    private final RsaUtil rsaUtil;
    private final RsaKeyService rsaKeyService;

    @GetMapping("/public-key")
    public ResponseEntity<PublicKeyResponse> getPublicKey() {
        try {
            log.info("Public key request received");

            // 生成 RSA 密钥对
            java.security.KeyPair keyPair = rsaUtil.generateKeyPair();
            String publicKey = rsaUtil.getPublicKeyString(keyPair.getPublic());
            String privateKey = rsaUtil.getPrivateKeyString(keyPair.getPrivate());

            // 存储私钥到 Redis 并获取 UUID
            String uuid = rsaKeyService.storePrivateKey(privateKey);

            PublicKeyResponse response = PublicKeyResponse.builder()
                    .publicKey(publicKey)
                    .uuid(uuid)
                    .timestamp(System.currentTimeMillis())
                    .build();

            return ResponseEntity.ok(response);
        } catch (Exception e) {
            log.error("Failed to generate public key", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    @PostMapping("/register")
    public ResponseEntity<?> register(@Valid @RequestBody RegisterRequest request) {
        try {
            log.info("Registration request received for username: {}", request.getUsername());
            RegisterResponse response = userService.register(request);
            return ResponseEntity.ok(response);
        } catch (IllegalArgumentException e) {
            log.error("Registration failed: {}", e.getMessage());
            return ResponseEntity.badRequest()
                    .body(createErrorResponse(e.getMessage()));
        } catch (Exception e) {
            log.error("Registration error", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(createErrorResponse("注册失败，请稍后重试"));
        }
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(@Valid @RequestBody LoginRequest request) {
        try {
            log.info("Login request received for username: {}", request.getUsername());
            LoginResponse response = userService.login(request);
            return ResponseEntity.ok(response);
        } catch (IllegalArgumentException e) {
            log.error("Login failed: {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(createErrorResponse(e.getMessage()));
        } catch (Exception e) {
            log.error("Login error", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(createErrorResponse("登录失败，请稍后重试"));
        }
    }

    private Map<String, String> createErrorResponse(String message) {
        Map<String, String> error = new HashMap<>();
        error.put("message", message);
        return error;
    }

}
