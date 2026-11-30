package net.pearl.features;

import org.yaml.snakeyaml.DumperOptions;
import org.yaml.snakeyaml.LoaderOptions;
import org.yaml.snakeyaml.Yaml;
import org.yaml.snakeyaml.constructor.Constructor;
import org.yaml.snakeyaml.representer.Representer;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.io.Reader;
import java.io.StringWriter;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

/**
 * Utility helper class for YAML configuration parsing and serialization
 * using SnakeYAML.
 */
public class YamlHelper {

    private YamlHelper() {
    }

    /**
     * Creates a standard configured Yaml instance.
     */
    public static Yaml createYaml() {
        DumperOptions dumperOptions = new DumperOptions();
        dumperOptions.setDefaultFlowStyle(DumperOptions.FlowStyle.BLOCK);
        dumperOptions.setPrettyFlow(true);
        dumperOptions.setIndent(2);

        LoaderOptions loaderOptions = new LoaderOptions();
        loaderOptions.setCodePointLimit(64 * 1024 * 1024); // 64 MB limit

        return new Yaml(new Constructor(loaderOptions), new Representer(dumperOptions), dumperOptions, loaderOptions);
    }

    /**
     * Parses a YAML string into a generic Map.
     */
    public static Map<String, Object> parseToMap(String yamlString) {
        Yaml yaml = createYaml();
        return yaml.load(yamlString);
    }

    /**
     * Parses YAML from an InputStream into a generic Map.
     */
    public static Map<String, Object> parseToMap(InputStream in) {
        Yaml yaml = createYaml();
        return yaml.load(in);
    }

    /**
     * Parses a YAML file into a generic Map.
     */
    public static Map<String, Object> parseToMap(Path path) throws IOException {
        try (InputStream in = Files.newInputStream(path)) {
            return parseToMap(in);
        }
    }

    /**
     * Deserializes YAML string into a specific typed Java class.
     */
    public static <T> T read(String yamlString, Class<T> clazz) {
        LoaderOptions loaderOptions = new LoaderOptions();
        loaderOptions.setCodePointLimit(64 * 1024 * 1024);
        Yaml yaml = new Yaml(new Constructor(clazz, loaderOptions));
        return yaml.load(yamlString);
    }

    /**
     * Deserializes YAML from an InputStream into a specific typed Java class.
     */
    public static <T> T read(InputStream in, Class<T> clazz) {
        LoaderOptions loaderOptions = new LoaderOptions();
        loaderOptions.setCodePointLimit(64 * 1024 * 1024);
        Yaml yaml = new Yaml(new Constructor(clazz, loaderOptions));
        return yaml.load(in);
    }

    /**
     * Deserializes YAML file into a specific typed Java class.
     */
    public static <T> T read(Path path, Class<T> clazz) throws IOException {
        try (InputStream in = Files.newInputStream(path)) {
            return read(in, clazz);
        }
    }

    /**
     * Dumps any object or map to a formatted YAML string.
     */
    public static String toYamlString(Object data) {
        Yaml yaml = createYaml();
        return yaml.dump(data);
    }

    /**
     * Writes an object as YAML directly to an OutputStream.
     */
    public static void write(OutputStream out, Object data) throws IOException {
        try (Writer writer = new OutputStreamWriter(out, StandardCharsets.UTF_8)) {
            Yaml yaml = createYaml();
            yaml.dump(data, writer);
        }
    }

    /**
     * Writes an object as YAML directly to a file.
     */
    public static void write(Path path, Object data) throws IOException {
        Path parent = path.getParent();
        if (parent != null && !Files.exists(parent)) {
            Files.createDirectories(parent);
        }
        try (OutputStream out = Files.newOutputStream(path)) {
            write(out, data);
        }
    }
}
