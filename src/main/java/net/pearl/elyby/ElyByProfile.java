package net.pearl.elyby;

import com.google.gson.Gson;
import com.google.gson.annotations.SerializedName;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Represents a player's profile data returned by Ely.by authentication server.
 */
public record ElyByProfile(
        String id,
        String name,
        List<Property> properties
) {
    public record Property(
            String name,
            String value,
            String signature
    ) {
    }

    /**
     * Decodes the Base64 textures property payload into an {@link ElyByTextures} object.
     */
    public Optional<ElyByTextures> getTextures() {
        if (properties == null) {
            return Optional.empty();
        }
        for (Property prop : properties) {
            if ("textures".equalsIgnoreCase(prop.name()) && prop.value() != null) {
                try {
                    byte[] decoded = Base64.getDecoder().decode(prop.value());
                    String json = new String(decoded, StandardCharsets.UTF_8);
                    ElyByTextures textures = new Gson().fromJson(json, ElyByTextures.class);
                    return Optional.ofNullable(textures);
                } catch (Exception ignored) {
                }
            }
        }
        return Optional.empty();
    }

    /**
     * Helper record representing the parsed "textures" property value.
     */
    public record ElyByTextures(
            long timestamp,
            String profileId,
            String profileName,
            Map<String, TextureInfo> textures
    ) {
        public Optional<String> getSkinUrl() {
            if (textures != null && textures.containsKey("SKIN")) {
                return Optional.ofNullable(textures.get("SKIN").url());
            }
            return Optional.empty();
        }

        public Optional<String> getCapeUrl() {
            if (textures != null && textures.containsKey("CAPE")) {
                return Optional.ofNullable(textures.get("CAPE").url());
            }
            return Optional.empty();
        }

        public boolean isSlimModel() {
            if (textures != null && textures.containsKey("SKIN")) {
                TextureInfo skin = textures.get("SKIN");
                return skin.metadata() != null && "slim".equalsIgnoreCase(skin.metadata().get("model"));
            }
            return false;
        }
    }

    public record TextureInfo(
            String url,
            Map<String, String> metadata
    ) {
    }
}
