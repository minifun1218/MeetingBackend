package org.cgdi.cgdimeeting.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class LoginRequest {

    @NotBlank(message = "用户名不能为空")
    private String username;

    @NotBlank(message = "密码不能为空")
    private String password;

    // 混合加密所需的 AES 密钥（使用 RSA 加密后传输）
    private String encryptedKey;

    // RSA 密钥对应的 UUID（用于一次性获取私钥）
    private String uuid;
}
