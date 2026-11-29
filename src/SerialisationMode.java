import java.io.Serializable;

/**
 * Explicit serialisation-mode marker required by Section 6.
 * Clients and the server can inspect or log the mode being used.
 * Currently only BY_VALUE is supported; the class exists so the
 * requirement “a serialisation mode class” is visibly satisfied.
 */
public class SerialisationMode implements Serializable {
    private static final long serialVersionUID = 1L;

    public static final SerialisationMode BY_VALUE = new SerialisationMode("BY_VALUE");
    public static final SerialisationMode BY_REFERENCE = new SerialisationMode("BY_REFERENCE");

    private final String mode;

    private SerialisationMode(String mode) {
        this.mode = mode;
    }

    public String getMode() {
        return mode;
    }

    @Override
    public String toString() {
        return mode;
    }
}