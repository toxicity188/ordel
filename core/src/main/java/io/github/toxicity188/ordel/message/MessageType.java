package io.github.toxicity188.ordel.message;

/**
 * Selects a dictionary header for an outgoing message.
 * @since 1.0.0
 */
public enum MessageType {
    /**
     * Informational output.
     * @since 1.0.0
     */
    INFO,
    /**
     * Warning output.
     * @since 1.0.0
     */
    WARN,
    /**
     * Error output.
     * @since 1.0.0
     */
    ERROR,
    /**
     * Body only.
     * @since 1.0.0
     */
    RAW
}
