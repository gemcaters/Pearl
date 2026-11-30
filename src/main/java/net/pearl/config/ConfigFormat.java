package net.pearl.config;

/**
 * Supported configuration file formats.
 */
public enum ConfigFormat {
    /**
     * TOML format (.toml), default for NeoForge config system.
     */
    TOML,

    /**
     * YAML format (.yaml or .yml).
     */
    YAML,

    /**
     * JSON format (.json).
     */
    JSON;

    /**
     * Infers config format from file name or extension.
     */
    public static ConfigFormat fromFileName(String fileName) {
        if (fileName == null) return TOML;
        String lower = fileName.toLowerCase();
        if (lower.endsWith(".yaml") || lower.endsWith(".yml")) {
            return YAML;
        }
        if (lower.endsWith(".json")) {
            return JSON;
        }
        return TOML;
    }
}
