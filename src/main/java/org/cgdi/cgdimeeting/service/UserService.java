package org.cgdi.cgdimeeting.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.cgdi.cgdimeeting.dto.*;
import org.cgdi.cgdimeeting.entity.User;
import org.cgdi.cgdimeeting.repository.UserRepository;
import org.cgdi.cgdimeeting.util.CryptoUtil;
import org.cgdi.cgdimeeting.util.RsaUtil;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.PrivateKey;
import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
@Slf4j
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenService jwtTokenService;
    private final CryptoUtil cryptoUtil;
    private final RsaUtil rsaUtil;
    private final RsaKeyService rsaKeyService;

    @Transactional
    public RegisterResponse register(RegisterRequest request) {

        log.info("正在处理用户名注册: {}", request.getUsername());

        // Decrypt password using hybrid RSA + AES when provided

        String password = decryptPassword(
                request.getPassword(),
                request.getUuid(),
                request.getEncryptedKey()
        );
        log.info("密码: %s".formatted(password));

        // Check if username exists
        if (userRepository.existsByUsername(request.getUsername())) {
            throw new IllegalArgumentException("用户名已存在");
        }

        // Check if email exists
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new IllegalArgumentException("邮箱已被注册");
        }

        // Validate password strength
        validatePasswordStrength(password);

        // Create new user
        User user = new User();
        user.setUsername(request.getUsername());
        user.setEmail(request.getEmail());
        user.setDisplayName(request.getDisplayName());
        user.setPassword(passwordEncoder.encode(password));
        user.setRole(request.getRole() != null ? request.getRole() : User.UserRole.PARTICIPANT);

        User savedUser = userRepository.save(user);
        log.info("用户注册成功: {}", savedUser.getUsername());

        return RegisterResponse.builder()
                .message("注册成功")
                .user(convertToDTO(savedUser))
                .build();
    }

    @Transactional
    public LoginResponse login(LoginRequest request) {
        log.info("正在处理用户名登录: {}", request.getUsername());

        // Decrypt password (RSA or AES)
        String password = decryptPassword(
                request.getPassword(),
                request.getUuid(),
                request.getEncryptedKey()
        );

        log.debug("解码成功 密码为: {}", password);

        // Find user by username
        User user = userRepository.findByUsername(request.getUsername())
                .orElseThrow(() -> new IllegalArgumentException("用户名或密码错误"));

        // Verify password
        log.info("用户登录验证通过: {},  {}", user.getPassword(), password);

        if (!passwordEncoder.matches(password, user.getPassword())) {
            throw new IllegalArgumentException("用户名或密码错误");
        }

        // Update last login time
        user.setLastLoginAt(LocalDateTime.now());
        userRepository.save(user);

        // Generate JWT token
        String token = jwtTokenService.generateToken(user);

        log.info("用户登录成功: {}", user.getUsername());

        return LoginResponse.builder()
                .token(token)
                .user(convertToDTO(user))
                .message("登录成功")
                .build();
    }

    private void validatePasswordStrength(String password) {
        boolean hasNumber = password.matches(".*\\d.*");
        boolean hasLetter = password.matches(".*[a-zA-Z].*");

        if (!hasNumber || !hasLetter) {
            throw new IllegalArgumentException("密码必须包含字母和数字");
        }
    }

    private UserDTO convertToDTO(User user) {
        return UserDTO.builder()
                .id(user.getId())
                .username(user.getUsername())
                .email(user.getEmail())
                .displayName(user.getDisplayName())
                .role(user.getRole())
                .avatar(user.getAvatar())
                .createdAt(user.getCreatedAt())
                .lastLoginAt(user.getLastLoginAt())
                .build();
    }

    public User findByUsername(String username) {
        return userRepository.findByUsername(username)
                .orElseThrow(() -> new IllegalArgumentException("用户不存在"));
    }

    /**
     * 解密密码（支持 RSA 和 AES）
     */
    private String decryptPassword(String password, String uuid, String encryptedKey) {
        // 如果提供了 UUID，则说明是 RSA + AES 混合加密
        if (uuid != null && !uuid.isEmpty()) {
            return decryptPasswordWithRsa(password, encryptedKey, uuid);
        }

        // 否则尝试 AES 解密或使用明文（兼容旧版客户端）
        return decryptPasswordIfNeeded(password);
    }

    /**
     * 使用 RSA 解密密码
     */
    private String decryptPasswordWithRsa(String encryptedPassword, String encryptedKey, String uuid) {
        try {
            log.info("=== RSA 解密开始 ===");
            log.info("UUID: {}", uuid);
            log.info("加密密码 (前50字符): {}",
                    encryptedPassword != null && encryptedPassword.length() > 50
                            ? encryptedPassword.substring(0, 50) + "..."
                            : encryptedPassword);
            log.info("加密密钥 (前50字符): {}",
                    encryptedKey != null && encryptedKey.length() > 50
                            ? encryptedKey.substring(0, 50) + "..."
                            : encryptedKey);

            // 从 Redis 获取私钥
            String privateKeyStr = rsaKeyService.getPrivateKey(uuid);
            PrivateKey privateKey = rsaUtil.getPrivateKeyFromString(privateKeyStr);
            log.info("私钥字符串为: {}", privateKeyStr);
            log.info("私钥对象为: {}", privateKey);
            // 先用 RSA 解密出 AES 密钥
            String aesKey = encryptedKey != null ? rsaUtil.decrypt(encryptedKey, privateKey) : null;

            if (aesKey != null) {
                log.info("AES 密钥解密成功，长度: {}", aesKey.length());
                // 使用 AES 密钥和 UUID 解密密码
                String decrypted = cryptoUtil.decryptWithProvidedKey(encryptedPassword, aesKey, uuid);
                log.info("RSA + AES 混合解密密码成功");

                // 只有解密成功才删除私钥
                rsaKeyService.deletePrivateKey(uuid);
                log.info("已删除 UUID 对应的私钥: {}", uuid);

                return decrypted;
            }

            // 没有 encryptedKey 时退化为旧逻辑
            String decrypted = rsaUtil.decrypt(encryptedPassword, privateKey);
            log.debug("RSA 解密密码成功");

            // 解密成功才删除私钥
            rsaKeyService.deletePrivateKey(uuid);
            log.info("已删除 UUID 对应的私钥: {}", uuid);

            return decrypted;
        } catch (IllegalArgumentException e) {
            // 密钥不存在或已过期，降级到 AES/明文
            log.warn("未找到 RSA 密钥或已过期，降级使用 AES/明文: {}", e.getMessage());
            return decryptPasswordIfNeeded(encryptedPassword);
        } catch (Exception e) {
            log.error("RSA 解密密码失败，尝试降级方案", e);
            return decryptPasswordIfNeeded(encryptedPassword);
        }
    }

    /**
     * 解密密码（AES 加密）
     */
    private String decryptPasswordIfNeeded(String password) {
        if (cryptoUtil.isEncrypted(password)) {
            log.debug("密码已加密，正在解密...");
            String decrypted = cryptoUtil.decrypt(password);
            log.debug("密码解密成功");
            return decrypted;
        }
        log.debug("密码未加密，按原样使用");
        return password;
    }
}