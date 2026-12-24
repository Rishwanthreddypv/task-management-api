package com.growfin.task_management_api.support;

import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.util.Base64;

public abstract class TestJwtKeys {
    private static final KeyPair KEYS;
    private static final Path PUBLIC_KEY;
    private static final Path PRIVATE_KEY;

    static {
        try {
            KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
            generator.initialize(2048);
            KEYS = generator.generateKeyPair();
            Path directory = Files.createTempDirectory("task-api-test-keys-");
            directory.toFile().deleteOnExit();
            PUBLIC_KEY = directory.resolve("public.pem");
            PRIVATE_KEY = directory.resolve("private.pem");
            writePem(PUBLIC_KEY, "PUBLIC KEY", KEYS.getPublic().getEncoded());
            writePem(PRIVATE_KEY, "PRIVATE KEY", KEYS.getPrivate().getEncoded());
        } catch (Exception ex) {
            throw new ExceptionInInitializerError(ex);
        }
    }

    private static void writePem(Path path, String label, byte[] bytes) throws Exception {
        Files.writeString(path, "-----BEGIN " + label + "-----\n"
                + Base64.getMimeEncoder().encodeToString(bytes)
                + "\n-----END " + label + "-----\n");
        path.toFile().deleteOnExit();
    }

    @DynamicPropertySource
    static void keys(DynamicPropertyRegistry registry) {
        registry.add("app.jwt.public-key", () -> PUBLIC_KEY.toUri().toString());
        registry.add("app.jwt.private-key", () -> PRIVATE_KEY.toUri().toString());
    }
}
