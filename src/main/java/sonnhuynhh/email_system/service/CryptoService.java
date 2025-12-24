package sonnhuynhh.email_system.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import sonnhuynhh.email_system.model.User;
import sonnhuynhh.email_system.repository.UserRepository;

import javax.crypto.Cipher;
import javax.crypto.spec.IvParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.X509EncodedKeySpec;
import java.util.Base64;

@Service
public class CryptoService {
    
    @Value("${crypto.aes.key}")
    private String aesKey;
    
    private final UserRepository userRepository;
    
    public CryptoService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }
    
    /**
     * Mã hóa nội dung bằng AES-256
     */
    public String encrypt(String content) {
        try {
            // Đảm bảo key có đúng 32 bytes cho AES-256
            byte[] keyBytes = adjustKeyLength(aesKey.getBytes(StandardCharsets.UTF_8), 32);
            SecretKeySpec secretKey = new SecretKeySpec(keyBytes, "AES");
            
            // Tạo IV ngẫu nhiên
            byte[] iv = new byte[16];
            SecureRandom random = new SecureRandom();
            random.nextBytes(iv);
            IvParameterSpec ivSpec = new IvParameterSpec(iv);
            
            Cipher cipher = Cipher.getInstance("AES/CBC/PKCS5Padding");
            cipher.init(Cipher.ENCRYPT_MODE, secretKey, ivSpec);
            
            byte[] encrypted = cipher.doFinal(content.getBytes(StandardCharsets.UTF_8));
            
            // Kết hợp IV + encrypted data
            byte[] combined = new byte[iv.length + encrypted.length];
            System.arraycopy(iv, 0, combined, 0, iv.length);
            System.arraycopy(encrypted, 0, combined, iv.length, encrypted.length);
            
            return Base64.getEncoder().encodeToString(combined);
        } catch (Exception e) {
            throw new RuntimeException("Encryption failed", e);
        }
    }
    
    /**
     * Giải mã nội dung AES-256
     */
    public String decrypt(String encryptedContent) {
        try {
            byte[] combined = Base64.getDecoder().decode(encryptedContent);
            
            // Tách IV và encrypted data
            byte[] iv = new byte[16];
            byte[] encrypted = new byte[combined.length - 16];
            System.arraycopy(combined, 0, iv, 0, 16);
            System.arraycopy(combined, 16, encrypted, 0, encrypted.length);
            
            byte[] keyBytes = adjustKeyLength(aesKey.getBytes(StandardCharsets.UTF_8), 32);
            SecretKeySpec secretKey = new SecretKeySpec(keyBytes, "AES");
            IvParameterSpec ivSpec = new IvParameterSpec(iv);
            
            Cipher cipher = Cipher.getInstance("AES/CBC/PKCS5Padding");
            cipher.init(Cipher.DECRYPT_MODE, secretKey, ivSpec);
            
            byte[] decrypted = cipher.doFinal(encrypted);
            return new String(decrypted, StandardCharsets.UTF_8);
        } catch (Exception e) {
            throw new RuntimeException("Decryption failed", e);
        }
    }
    
    /**
     * Ký số bằng RSA private key
     */
    public String sign(String content, String privateKeyBase64) {
        try {
            byte[] privateKeyBytes = Base64.getDecoder().decode(privateKeyBase64);
            PKCS8EncodedKeySpec keySpec = new PKCS8EncodedKeySpec(privateKeyBytes);
            KeyFactory keyFactory = KeyFactory.getInstance("RSA");
            PrivateKey privateKey = keyFactory.generatePrivate(keySpec);
            
            Signature signature = Signature.getInstance("SHA256withRSA");
            signature.initSign(privateKey);
            signature.update(content.getBytes(StandardCharsets.UTF_8));
            
            return Base64.getEncoder().encodeToString(signature.sign());
        } catch (Exception e) {
            throw new RuntimeException("Signing failed", e);
        }
    }
    
    /**
     * Ký số sử dụng private key của user
     */
    public String signWithUserKey(String content, User user) {
        return sign(content, user.getPrivateKeyEncrypted());
    }
    
    /**
     * Xác thực chữ ký bằng RSA public key
     */
    public boolean verify(String content, String signatureBase64, String publicKeyBase64) {
        try {
            byte[] publicKeyBytes = Base64.getDecoder().decode(publicKeyBase64);
            X509EncodedKeySpec keySpec = new X509EncodedKeySpec(publicKeyBytes);
            KeyFactory keyFactory = KeyFactory.getInstance("RSA");
            PublicKey publicKey = keyFactory.generatePublic(keySpec);
            
            Signature signature = Signature.getInstance("SHA256withRSA");
            signature.initVerify(publicKey);
            signature.update(content.getBytes(StandardCharsets.UTF_8));
            
            byte[] signatureBytes = Base64.getDecoder().decode(signatureBase64);
            return signature.verify(signatureBytes);
        } catch (Exception e) {
            return false;
        }
    }
    
    /**
     * Xác thực chữ ký của user
     */
    public boolean verifyWithUserKey(String content, String signatureBase64, User user) {
        return verify(content, signatureBase64, user.getPublicKey());
    }
    
    /**
     * Tạo cặp khóa RSA mới
     */
    public KeyPair generateKeyPair() {
        try {
            KeyPairGenerator keyGen = KeyPairGenerator.getInstance("RSA");
            keyGen.initialize(2048);
            return keyGen.generateKeyPair();
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("Failed to generate key pair", e);
        }
    }
    
    /**
     * Điều chỉnh độ dài key cho AES
     */
    private byte[] adjustKeyLength(byte[] key, int length) {
        byte[] result = new byte[length];
        if (key.length >= length) {
            System.arraycopy(key, 0, result, 0, length);
        } else {
            System.arraycopy(key, 0, result, 0, key.length);
            // Padding với zeros
            for (int i = key.length; i < length; i++) {
                result[i] = 0;
            }
        }
        return result;
    }
}
