package game.save;

import javax.crypto.Cipher;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.PBEKeySpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.ByteBuffer;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.Arrays;

final class SaveCipher {

    private static final int SALT_LENGTH = 16;
    private static final int NONCE_LENGTH = 12;
    private static final int TAG_LENGTH_BITS = 128;
    private static final int KEY_LENGTH_BITS = 256;
    private static final int PBKDF2_ITERATIONS = 210_000;
    private static final byte[] MAGIC = {'S', 'A', 'O', '1'};
    private static final SecureRandom RANDOM = new SecureRandom();

    byte[] encrypt(byte[] plaintext, char[] password) throws GeneralSecurityException {
        validatePassword(password);
        byte[] salt = new byte[SALT_LENGTH];
        byte[] nonce = new byte[NONCE_LENGTH];
        // Cada guardado lleva salt y nonce nuevos; la clave derivada también cambia con el salt.
        RANDOM.nextBytes(salt);
        RANDOM.nextBytes(nonce);

        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.ENCRYPT_MODE, deriveKey(password, salt), new GCMParameterSpec(TAG_LENGTH_BITS, nonce));
        cipher.updateAAD(MAGIC);
        cipher.updateAAD(salt);
        byte[] ciphertext = cipher.doFinal(plaintext);
        return ByteBuffer.allocate(MAGIC.length + SALT_LENGTH + NONCE_LENGTH + ciphertext.length)
                .put(MAGIC).put(salt).put(nonce).put(ciphertext).array();
    }

    byte[] decrypt(byte[] file, char[] password) throws GeneralSecurityException {
        validatePassword(password);
        int headerLength = MAGIC.length + SALT_LENGTH + NONCE_LENGTH;
        if (file.length < headerLength + TAG_LENGTH_BITS / 8) {
            throw new GeneralSecurityException("Save file is empty or incomplete.");
        }

        ByteBuffer buffer = ByteBuffer.wrap(file);
        byte[] magic = new byte[MAGIC.length];
        byte[] salt = new byte[SALT_LENGTH];
        byte[] nonce = new byte[NONCE_LENGTH];
        buffer.get(magic).get(salt).get(nonce);
        if (!Arrays.equals(magic, MAGIC)) {
            throw new GeneralSecurityException("Save file corrupted or modified!");
        }
        byte[] ciphertext = new byte[buffer.remaining()];
        buffer.get(ciphertext);

        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.DECRYPT_MODE, deriveKey(password, salt), new GCMParameterSpec(TAG_LENGTH_BITS, nonce));
        cipher.updateAAD(MAGIC);
        cipher.updateAAD(salt);
        return cipher.doFinal(ciphertext);
    }

    private SecretKeySpec deriveKey(char[] password, byte[] salt) throws GeneralSecurityException {
        PBEKeySpec spec = new PBEKeySpec(password, salt, PBKDF2_ITERATIONS, KEY_LENGTH_BITS);
        try {
            byte[] key = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                    .generateSecret(spec).getEncoded();
            try {
                return new SecretKeySpec(key, "AES");
            } finally {
                Arrays.fill(key, (byte) 0);
            }
        } finally {
            spec.clearPassword();
        }
    }

    private void validatePassword(char[] password) throws GeneralSecurityException {
        if (password == null || password.length < 8) {
            throw new GeneralSecurityException("The save password must contain at least 8 characters.");
        }
    }
}
