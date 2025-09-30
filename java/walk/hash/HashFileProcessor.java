package info.kgeorgiy.ja.Korzhikov.walk.hash;

import info.kgeorgiy.ja.Korzhikov.walk.FileProcessor;
import info.kgeorgiy.ja.Korzhikov.walk.Util;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

public class HashFileProcessor implements FileProcessor {
    private static final int HASH_LENGTH = 16;
    private static final int BUFF_SIZE = 1 << 10;
    private static final String HASH_ON_FAIL = "0".repeat(HASH_LENGTH);

    private final String hashAlgorithmName;

    private final MessageDigest digest;

    public HashFileProcessor(String hashAlgorithmName) throws NoSuchAlgorithmException {
        this.hashAlgorithmName = hashAlgorithmName;

        digest = MessageDigest.getInstance(hashAlgorithmName);
    }

    @Override
    public String process(Path file) {
        digest.reset();

        try (InputStream fis = Files.newInputStream(file)) {
            byte[] buffer = new byte[BUFF_SIZE];
            int bytesRead;

            while ((bytesRead = fis.read(buffer)) != -1) {
                digest.update(buffer, 0, bytesRead);
            }
        } catch (IOException e) {
            Util.printError(e);
            return HASH_ON_FAIL;
        }

        return formatBytes(digest.digest());
    }

    @Override
    public String onFail() {
        return HASH_ON_FAIL;
    }

    private String formatBytes(byte[] bytes) {
        StringBuilder hexString = new StringBuilder();

        for (int i = 0; i < HASH_LENGTH / 2; i++) {
            hexString.append(String.format("%02x", bytes[i]));
        }
        return hexString.toString();
    }
}
