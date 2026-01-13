package org.cgdi.cgdimeeting.dto;

import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;
import org.cgdi.cgdimeeting.config.UserRoleDeserializer;
import org.cgdi.cgdimeeting.entity.User.UserRole;

@Data
public class RegisterRequest {

    @NotBlank(message = "用户名不能为空")
    @Size(min = 3, max = 20, message = "用户名长度必须在3-20个字符之间")
    @Pattern(regexp = "^[a-zA-Z0-9_]+$", message = "用户名只能包含字母、数字和下划线")
    private String username;

    @NotBlank(message = "邮箱不能为空")
    @Email(message = "邮箱格式不正确")
    private String email;

    @NotBlank(message = "显示名称不能为空")
    @Size(min = 2, max = 50, message = "显示名称长度必须在2-50个字符之间")
    private String displayName;

    @NotBlank(message = "密码不能为空")
    @Size(min = 6, max = 50, message = "密码长度必须在6-50个字符之间")
    private String password;

    // 兼容旧版客户端的确认密码字段（新版前端已在客户端校验）
    private String confirmPassword;

    @JsonDeserialize(using = UserRoleDeserializer.class)
    private UserRole role = UserRole.PARTICIPANT;

    // 混合加密所需的 AES 密钥（使用 RSA 加密后传输）
    private String encryptedKey;

    // 对应存储在 Redis 中的私钥 UUID
    private String uuid;
}
