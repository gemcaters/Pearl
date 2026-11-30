package net.pearl.elyby;

/**
 * Built-in implementation of {@link AuthProvider} for Ely.by.
 */
public final class ElyByAuthProvider implements AuthProvider {

    public static final ElyByAuthProvider INSTANCE = new ElyByAuthProvider();

    private ElyByAuthProvider() {
    }

    @Override
    public String getId() {
        return "elyby";
    }

    @Override
    public String getDisplayName() {
        return "Ely.by";
    }

    @Override
    public String getCheckUrl() {
        return ElyByAuth.HAS_JOINED_URL;
    }

    @Override
    public String getPropertyUrl() {
        // Ely.by dedicated signed skin property endpoint
        return "https://authserver.ely.by/api/users/profiles/minecraft/{0}";
    }
}
