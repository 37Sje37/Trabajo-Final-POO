package game.save;

import java.security.GeneralSecurityException;

final class SaveCipher {

    private static final byte[] MAGIC = {'S', 'A', 'O', '2'};
    private static final int HEADER_LENGTH = MAGIC.length + 4;

    byte[] encrypt(byte[] plaintext, char[] password) throws GeneralSecurityException {
        validatePassword(password);
        int[] parameters = getParameters(password);
        byte[] file = new byte[HEADER_LENGTH + plaintext.length];

        System.arraycopy(MAGIC, 0, file, 0, MAGIC.length);
        writeChecksum(file, checksum(plaintext));

        for (int i = 0; i < plaintext.length; i++) {
            int value = plaintext[i] & 0xFF;
            value = (value + parameters[0]) & 0xFF;
            value = (value * parameters[1]) & 0xFF;
            value = (value - parameters[2]) & 0xFF;
            value = rotateRight(value, parameters[3]);
            file[HEADER_LENGTH + i] = (byte) (value ^ parameters[4]);
        }
        return file;
    }

    byte[] decrypt(byte[] file, char[] password) throws GeneralSecurityException {
        validatePassword(password);
        if (file.length < HEADER_LENGTH) {
            throw new GeneralSecurityException("El archivo guardado está incompleto.");
        }
        for (int i = 0; i < MAGIC.length; i++) {
            if (file[i] != MAGIC[i]) {
                throw new GeneralSecurityException("Formato de archivo no reconocido.");
            }
        }

        int expectedChecksum = readChecksum(file);
        int[] parameters = getParameters(password);
        byte[] plaintext = new byte[file.length - HEADER_LENGTH];

        for (int i = 0; i < plaintext.length; i++) {
            int value = (file[HEADER_LENGTH + i] & 0xFF) ^ parameters[4];
            value = rotateLeft(value, parameters[3]);
            value = (value + parameters[2]) & 0xFF;
            value = (value * parameters[5]) & 0xFF;
            value = (value - parameters[0]) & 0xFF;
            plaintext[i] = (byte) value;
        }

        if (checksum(plaintext) != expectedChecksum) {
            throw new GeneralSecurityException("Checksum incorrecto: contraseña incorrecta o archivo dañado.");
        }
        return plaintext;
    }

    private void validatePassword(char[] password) throws GeneralSecurityException {
        if (password == null || password.length != 5) {
            throw new GeneralSecurityException("La contraseña debe tener exactamente 5 caracteres ASCII imprimibles.");
        }
        for (char character : password) {
            if (character < 32 || character > 126) {
                throw new GeneralSecurityException("La contraseña debe tener exactamente 5 caracteres ASCII imprimibles.");
            }
        }
    }

    private int[] getParameters(char[] password) {
        int addition = password[0];
        int multiplier = password[1] | 1;
        int subtraction = password[2];
        int rotation = password[3] % 8;
        int mask = password[4];

        // Al ser impar, el multiplicador tiene inverso módulo 256.
        int inverse = 1;
        while ((multiplier * inverse) % 256 != 1) {
            inverse++;
        }
        return new int[]{addition, multiplier, subtraction, rotation, mask, inverse};
    }

    private int rotateRight(int value, int positions) {
        if (positions == 0) {
            return value;
        }
        return ((value >>> positions) | (value << (8 - positions))) & 0xFF;
    }

    private int rotateLeft(int value, int positions) {
        if (positions == 0) {
            return value;
        }
        return ((value << positions) | (value >>> (8 - positions))) & 0xFF;
    }

    private int checksum(byte[] bytes) {
        int result = 0;
        for (byte value : bytes) {
            result = result * 31 + (value & 0xFF);
        }
        return result;
    }

    private void writeChecksum(byte[] file, int checksum) {
        for (int i = 0; i < 4; i++) {
            file[MAGIC.length + i] = (byte) (checksum >>> (24 - i * 8));
        }
    }

    private int readChecksum(byte[] file) {
        int result = 0;
        for (int i = 0; i < 4; i++) {
            result = (result << 8) | (file[MAGIC.length + i] & 0xFF);
        }
        return result;
    }
}
