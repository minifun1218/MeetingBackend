package org.cgdi.cgdimeeting.util;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.Cipher;
import javax.crypto.spec.IvParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Arrays;
import java.util.Base64;

import javax.crypto.spec.GCMParameterSpec;

@Component
@Slf4j
public class CryptoUtil {

    @Value("${crypto.secret-key:zhck-meeting-secret-key-2024}")
    private String configuredSecretKey;

    // 备用密钥列表
    private static final String[] FALLBACK_KEYS = {
        "secret-key",
        "cgdi-meeting",
        "admin123"
    };

    /**
     * 检测密码是否被 CryptoJS 加密
     * CryptoJS 加密后的字符串通常以 "U2FsdGVk" 开头（Base64 编码的 "Salted__"）
     */
    public boolean isEncrypted(String password) {
        if (password == null || password.isEmpty()) {
            return false;
        }
        // CryptoJS AES 加密后的特征
        return password.startsWith("U2FsdGVk");
    }

    /**
     * 解密 CryptoJS AES 加密的密码
     * 优先使用配置的密钥，然后尝试备用密钥
     */
    public String decrypt(String encryptedPassword) {
        // 首先尝试配置的密钥
        try {
            String decrypted = decryptWithKey(encryptedPassword, configuredSecretKey);
            log.info("Successfully decrypted password with configured key");
            return decrypted;
        } catch (Exception e) {
            log.debug("Failed to decrypt with configured key, trying fallback keys...");
        }

        // 尝试备用密钥
        for (String secretKey : FALLBACK_KEYS) {
            try {
                String decrypted = decryptWithKey(encryptedPassword, secretKey);
                log.info("Successfully decrypted password with fallback key: {}",
                    secretKey.substring(0, Math.min(10, secretKey.length())) + "...");
                return decrypted;
            } catch (Exception e) {
                log.debug("Failed to decrypt with key: {}",
                    secretKey.substring(0, Math.min(10, secretKey.length())) + "...");
            }
        }

        // 如果所有密钥都失败，返回原始密码（可能是明文）
        log.warn("Failed to decrypt password with all keys, returning original password");
        return encryptedPassword;
    }

    /**
     * 使用客户端生成的 AES 密钥解密密码（RSA + AES 混合加密场景）
     * 前端加密方式：
     * - key: CryptoJS.enc.Utf8.parse(aesKey.substring(0, 32).padEnd(32, '0'))
     * - iv: CryptoJS.enc.Utf8.parse(uuid.substring(0, 16).padEnd(16, '0'))
     * @param encryptedPassword Base64 编码的密文
     * @param aesKey AES 密钥字符串
     * @param uuid 用于生成 IV 的 UUID
     */
    public String decryptWithProvidedKey(String encryptedPassword, String aesKey, String uuid) {
        if (encryptedPassword == null || encryptedPassword.isEmpty()) {
            throw new IllegalArgumentException("加密密码不能为空");
        }
        if (aesKey == null || aesKey.isEmpty()) {
            throw new IllegalArgumentException("AES 密钥不能为空");
        }
        if (uuid == null || uuid.isEmpty()) {
            throw new IllegalArgumentException("UUID 不能为空");
        }

        log.debug("Decrypting with UUID: {}, AES key length: {}", uuid, aesKey.length());

        byte[] cipherBytes = Base64.getDecoder().decode(encryptedPassword);

        // 前端: CryptoJS.enc.Utf8.parse(aesKey.substring(0, 32).padEnd(32, '0'))
        // 将 AES key 作为 UTF-8 字符串处理，取前 32 个字符，不足则右侧填充 '0'
        String keyString = aesKey.length() >= 32 ? aesKey.substring(0, 32) : padRight(aesKey, 32);
        byte[] keyBytes = keyString.getBytes(StandardCharsets.UTF_8);

        // 前端: CryptoJS.enc.Utf8.parse(uuid.substring(0, 16).padEnd(16, '0'))
        // 将 UUID 取前 16 个字符，不足则右侧填充 '0'
        String ivString = uuid.length() >= 16 ? uuid.substring(0, 16) : padRight(uuid, 16);
        byte[] iv = ivString.getBytes(StandardCharsets.UTF_8);

        log.debug("Key string: [{}], IV string: [{}]", keyString, ivString);

        try {
            String result = decryptAesCbcWithIv(cipherBytes, keyBytes, iv);
            log.info("Decryption successful! {}", result);
            return result;
        } catch (Exception e) {
            log.error("Failed to decrypt password: {}", e.getMessage());
            throw new IllegalArgumentException("密码解密失败: " + e.getMessage());
        }
    }

    private String padRight(String str, int length) {
        if (str.length() >= length) {
            return str;
        }
        StringBuilder sb = new StringBuilder(str);
        while (sb.length() < length) {
            sb.append('0');
        }
        return sb.toString();
    }

    /**
     * 使用客户端生成的 AES 密钥解密密码（兼容旧版本，不使用 UUID）
     */
    public String decryptWithProvidedKey(String encryptedPassword, String aesKey) {
        if (encryptedPassword == null || encryptedPassword.isEmpty()) {
            throw new IllegalArgumentException("加密密码不能为空");
        }
        if (aesKey == null || aesKey.isEmpty()) {
            throw new IllegalArgumentException("AES 密钥不能为空");
        }

        byte[] keyBytes = normalizeAesKey(decodeKeyBytes(aesKey));
        byte[] cipherBytes = Base64.getDecoder().decode(encryptedPassword);

        // 优先尝试 AES/GCM（12 或 16 字节 IV）
        for (int ivLength : new int[]{12, 16}) {
            if (cipherBytes.length > ivLength) {
                try {
                    return decryptAesGcm(cipherBytes, keyBytes, ivLength);
                } catch (Exception e) {
                    log.debug("Failed to decrypt AES/GCM payload (ivLength={}): {}", ivLength, e.getMessage());
                }
            }
        }

        // 退回到 AES/CBC/PKCS5（IV 包含在密文中）
        try {
            return decryptAesCbc(cipherBytes, keyBytes);
        } catch (Exception e) {
            log.error("Failed to decrypt password with provided AES key", e);
            throw new IllegalArgumentException("密码解密失败");
        }
    }

    /**
     * 使用指定密钥解密
     */
    private String decryptWithKey(String encryptedPassword, String secretKey) throws Exception {
        byte[] cipherData = Base64.getDecoder().decode(encryptedPassword);
        byte[] saltData = Arrays.copyOfRange(cipherData, 8, 16);

        MessageDigest md5 = MessageDigest.getInstance("MD5");
        byte[][] keyAndIV = generateKeyAndIV(32, 16, 1, saltData, secretKey.getBytes(StandardCharsets.UTF_8), md5);

        SecretKeySpec key = new SecretKeySpec(keyAndIV[0], "AES");
        IvParameterSpec iv = new IvParameterSpec(keyAndIV[1]);

        byte[] encrypted = Arrays.copyOfRange(cipherData, 16, cipherData.length);
        Cipher cipher = Cipher.getInstance("AES/CBC/PKCS5Padding");
        cipher.init(Cipher.DECRYPT_MODE, key, iv);

        byte[] decrypted = cipher.doFinal(encrypted);
        return new String(decrypted, StandardCharsets.UTF_8);
    }

    /**
     * 生成密钥和 IV（与 CryptoJS 兼容）
     */
    private byte[][] generateKeyAndIV(int keyLength, int ivLength, int iterations,
                                      byte[] salt, byte[] password, MessageDigest md) {
        int digestLength = md.getDigestLength();
        int requiredLength = (keyLength + ivLength + digestLength - 1) / digestLength * digestLength;
        byte[] generatedData = new byte[requiredLength];
        int generatedLength = 0;

        try {
            md.reset();

            while (generatedLength < keyLength + ivLength) {
                if (generatedLength > 0) {
                    md.update(generatedData, generatedLength - digestLength, digestLength);
                }

                md.update(password);
                if (salt != null) {
                    md.update(salt, 0, 8);
                }
                md.digest(generatedData, generatedLength, digestLength);

                for (int i = 1; i < iterations; i++) {
                    md.update(generatedData, generatedLength, digestLength);
                    md.digest(generatedData, generatedLength, digestLength);
                }

                generatedLength += digestLength;
            }

            byte[][] result = new byte[2][];
            result[0] = Arrays.copyOfRange(generatedData, 0, keyLength);
            result[1] = Arrays.copyOfRange(generatedData, keyLength, keyLength + ivLength);

            return result;
        } catch (Exception e) {
            throw new RuntimeException(e);
        } finally {
            Arrays.fill(generatedData, (byte) 0);
        }
    }

    private byte[] decodeKeyBytes(String aesKey) {
        // 优先尝试十六进制解码（64个字符 = 32字节）
        if (aesKey.length() == 64 && aesKey.matches("[0-9a-fA-F]+")) {
            log.info("Decoding AES key as hexadecimal (length: 64)");
            byte[] decoded = hexStringToBytes(aesKey);
            log.info("Decoded key bytes length: {}", decoded.length);
            return decoded;
        }

        // 尝试 Base64 解码
        try {
            log.info("Decoding AES key as Base64 (length: {})", aesKey.length());
            byte[] decoded = Base64.getDecoder().decode(aesKey);
            log.info("Decoded key bytes length: {}", decoded.length);
            return decoded;
        } catch (IllegalArgumentException e) {
            // 最后尝试十六进制
            try {
                log.info("Fallback to hexadecimal decoding");
                return hexStringToBytes(aesKey);
            } catch (Exception ignored) {
                log.info("Using UTF-8 bytes as fallback");
                return aesKey.getBytes(StandardCharsets.UTF_8);
            }
        }
    }

    private byte[] normalizeAesKey(byte[] rawKey) {
        int length = rawKey.length;
        if (length == 16 || length == 24 || length == 32) {
            return rawKey;
        }

        try {
            MessageDigest sha256 = MessageDigest.getInstance("SHA-256");
            byte[] hashed = sha256.digest(rawKey);
            return Arrays.copyOf(hashed, 32);
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("Unable to normalize AES key", e);
        }
    }

    private String decryptAesGcm(byte[] cipherBytes, byte[] keyBytes, int ivLength) throws Exception {
        if (cipherBytes.length <= ivLength) {
            throw new IllegalArgumentException("无效的密文");
        }
        byte[] iv = Arrays.copyOfRange(cipherBytes, 0, ivLength);
        byte[] encrypted = Arrays.copyOfRange(cipherBytes, ivLength, cipherBytes.length);

        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        SecretKeySpec key = new SecretKeySpec(keyBytes, "AES");
        GCMParameterSpec spec = new GCMParameterSpec(128, iv);
        cipher.init(Cipher.DECRYPT_MODE, key, spec);

        byte[] decrypted = cipher.doFinal(encrypted);
        return new String(decrypted, StandardCharsets.UTF_8);
    }

    /**
     * 使用指定的 IV 解密 AES/CBC 密文（密文不包含 IV）
     */
    private String decryptAesCbcWithIv(byte[] cipherBytes, byte[] keyBytes, byte[] iv) throws Exception {
        if (iv.length != 16) {
            throw new IllegalArgumentException("IV 长度必须为 16 字节");
        }

        Cipher cipher = Cipher.getInstance("AES/CBC/PKCS5Padding");
        SecretKeySpec key = new SecretKeySpec(keyBytes, "AES");
        IvParameterSpec ivSpec = new IvParameterSpec(iv);
        cipher.init(Cipher.DECRYPT_MODE, key, ivSpec);

        byte[] decrypted = cipher.doFinal(cipherBytes);
        return new String(decrypted, StandardCharsets.UTF_8);
    }

    /**
     * 解密 AES/CBC 密文（IV 包含在密文的前 16 字节中）
     */
    private String decryptAesCbc(byte[] cipherBytes, byte[] keyBytes) throws Exception {
        if (cipherBytes.length <= 16) {
            throw new IllegalArgumentException("无效的密文");
        }
        byte[] iv = Arrays.copyOfRange(cipherBytes, 0, 16);
        byte[] encrypted = Arrays.copyOfRange(cipherBytes, 16, cipherBytes.length);

        Cipher cipher = Cipher.getInstance("AES/CBC/PKCS5Padding");
        SecretKeySpec key = new SecretKeySpec(keyBytes, "AES");
        IvParameterSpec ivSpec = new IvParameterSpec(iv);
        cipher.init(Cipher.DECRYPT_MODE, key, ivSpec);

        byte[] decrypted = cipher.doFinal(encrypted);
        return new String(decrypted, StandardCharsets.UTF_8);
    }

    private byte[] hexStringToBytes(String hex) {
        String cleanHex = hex.replaceAll("[^0-9A-Fa-f]", "");
        if (cleanHex.length() % 2 != 0) {
            throw new IllegalArgumentException("Invalid hex string");
        }
        byte[] bytes = new byte[cleanHex.length() / 2];
        for (int i = 0; i < cleanHex.length(); i += 2) {
            bytes[i / 2] = (byte) Integer.parseInt(cleanHex.substring(i, i + 2), 16);
        }
        return bytes;
    }

    private String bytesToHex(byte[] bytes) {
        StringBuilder sb = new StringBuilder();
        for (byte b : bytes) {
            sb.append(String.format("%02x", b));
        }
        return sb.toString();
    }
}
