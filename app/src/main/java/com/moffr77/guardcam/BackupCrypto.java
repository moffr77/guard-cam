package com.moffr77.guardcam;

import java.io.ByteArrayOutputStream;
import java.security.SecureRandom;
import java.util.Arrays;

import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.PBEKeySpec;
import javax.crypto.spec.SecretKeySpec;

/**
 * تشفير النسخة الاحتياطية بكلمة سر المستخدم: AES-256-GCM، ومفتاح مشتق بـPBKDF2.
 * الملف بيبدأ بـ«GCBK1» + ملح (١٦ بايت) + IV (١٢ بايت) + النص المشفّر.
 * مفيش كلمة سر بتتخزن في أي مكان — لو المستخدم نسيها، النسخة مش بتتفتح.
 */
public final class BackupCrypto {

    public static final byte[] MAGIC = new byte[] { 'G', 'C', 'B', 'K', '1' };
    public static final String EXT = ".gcb";
    private static final int SALT = 16;
    private static final int IV = 12;
    private static final int ITER = 120000;

    private BackupCrypto() { }

    public static boolean looksEncrypted(byte[] data) {
        if (data == null || data.length < MAGIC.length + SALT + IV) return false;
        for (int i = 0; i < MAGIC.length; i++) if (data[i] != MAGIC[i]) return false;
        return true;
    }

    public static byte[] encrypt(byte[] plain, String password) throws Exception {
        SecureRandom rnd = new SecureRandom();
        byte[] salt = new byte[SALT];
        byte[] iv = new byte[IV];
        rnd.nextBytes(salt);
        rnd.nextBytes(iv);
        Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
        c.init(Cipher.ENCRYPT_MODE, key(password, salt), new GCMParameterSpec(128, iv));
        byte[] ct = c.doFinal(plain);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        out.write(MAGIC, 0, MAGIC.length);
        out.write(salt, 0, salt.length);
        out.write(iv, 0, iv.length);
        out.write(ct, 0, ct.length);
        return out.toByteArray();
    }

    public static byte[] decrypt(byte[] data, String password) throws Exception {
        if (!looksEncrypted(data)) throw new IllegalArgumentException("مش ملف مشفّر");
        byte[] salt = Arrays.copyOfRange(data, MAGIC.length, MAGIC.length + SALT);
        byte[] iv = Arrays.copyOfRange(data, MAGIC.length + SALT, MAGIC.length + SALT + IV);
        Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
        c.init(Cipher.DECRYPT_MODE, key(password, salt), new GCMParameterSpec(128, iv));
        return c.doFinal(data, MAGIC.length + SALT + IV, data.length - MAGIC.length - SALT - IV);
    }

    private static SecretKey key(String password, byte[] salt) throws Exception {
        PBEKeySpec spec = new PBEKeySpec(password.toCharArray(), salt, ITER, 256);
        SecretKeyFactory f = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA1");
        return new SecretKeySpec(f.generateSecret(spec).getEncoded(), "AES");
    }
}
