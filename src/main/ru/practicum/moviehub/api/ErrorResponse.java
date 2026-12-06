package ru.practicum.moviehub.api;

public class ErrorResponse {
    /** Error message sent to the client. */
    private final String message;

    /**
     * Creates an error response with the supplied message.
     *
     * @param errorMessage message to send to the client
     */
    public ErrorResponse(final String errorMessage) {
        message = errorMessage;
    }

    /**
     * Returns the error message.
     *
     * @return message sent to the client
     */
    public String getMessage() {
        return message;
    }
}
