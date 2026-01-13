package org.cgdi.cgdimeeting.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.util.UUID;
import java.util.concurrent.TimeUnit;

@Service
@RequiredArgsConstructor
@Slf4j
public class RsaKeyService {

    private static final String PRIVATE_KEY_PREFIX = "rsa:private:";
    private static final long KEY_EXPIRE_MINUTES = 5;

    private final StringRedisTemplate redisTemplate;

    /**
     * 存储私钥到 Redis
     */
    public String storePrivateKey(String privateKey) {
        String uuid = UUID.randomUUID().toString();
        String key = PRIVATE_KEY_PREFIX + uuid;

        redisTemplate.opsForValue().set(key, privateKey, KEY_EXPIRE_MINUTES, TimeUnit.MINUTES);
        log.info("Stored private key with UUID: {}", uuid);

        return uuid;
    }

    /**
     * 从 Redis 获取私钥
     */
    public String getPrivateKey(String uuid) {
        String key = PRIVATE_KEY_PREFIX + uuid;
        String privateKey = redisTemplate.opsForValue().get(key);

        if (privateKey == null) {
            log.warn("Private key not found for UUID: {}", uuid);
            throw new IllegalArgumentException("密钥已过期或不存在");
        }

        return privateKey;
    }

    /**
     * 删除私钥（使用后删除）
     */
    public void deletePrivateKey(String uuid) {
        String key = PRIVATE_KEY_PREFIX + uuid;
        redisTemplate.delete(key);
        log.info("Deleted private key with UUID: {}", uuid);
    }
}
