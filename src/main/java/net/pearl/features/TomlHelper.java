package net.pearl.features;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.dataformat.toml.TomlMapper;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

/**
 * Utility helper class for TOML configuration parsing and serialization
 * using Jackson TOML dataformat.
 */
public class TomlHelper {

    private static final TomlMapper MAPPER = new TomlMapper();

    private TomlHelper() {
    }

    /**
     * Returns the shared TomlMapper instance.
     */
    public static TomlMapper mapper() {
        return MAPPER;
    }

    /**
     * Parses TOML string into a Map of Key-Value pairs.
     */
    public static Map<String, Object> parseToMap(String toml) throws IOException {
        return MAPPER.readValue(toml, new TypeReference<Map<String, Object>>() {});
    }

    /**
     * Parses TOML from an InputStream into a Map.
     */
    public static Map<String, Object> parseToMap(InputStream in) throws IOException {
        return MAPPER.readValue(in, new TypeReference<Map<String, Object>>() {});
    }

    /**
     * Parses a TOML file into a Map.
     */
    public static Map<String, Object> parseToMap(Path path) throws IOException {
        try (InputStream in = Files.newInputStream(path)) {
            return parseToMap(in);
        }
    }

    /**
     * Deserializes TOML string to a specific Java class/record.
     */
    public static <T> T read(String toml, Class<T> clazz) throws IOException {
        return MAPPER.readValue(toml, clazz);
    }

    /**
     * Deserializes TOML from an InputStream to a specific Java class/record.
     */
    public static <T> T read(InputStream in, Class<T> clazz) throws IOException {
        return MAPPER.readValue(in, clazz);
    }

    /**
     * Deserializes TOML file to a specific Java class/record.
     */
    public static <T> T read(Path path, Class<T> clazz) throws IOException {
        try (InputStream in = Files.newInputStream(path)) {
            return read(in, clazz);
        }
    }

    /**
     * Serializes an object/map to a TOML string.
     */
    public static String toTomlString(Object object) throws IOException {
        return MAPPER.writeValueAsString(object);
    }

    /**
     * Writes an object/map as TOML to an OutputStream.
     */
    public static void write(OutputStream out, Object object) throws IOException {
        MAPPER.writeValue(out, object);
    }

    /**
     * Writes an object/map as TOML directly to a file.
     */
    public static void write(Path path, Object object) throws IOException {
        Path parent = path.getParent();
        if (parent != null && !Files.exists(parent)) {
            Files.createDirectories(parent);
        }
        try (OutputStream out = Files.newOutputStream(path)) {
            write(out, object);
        }
    }
}
