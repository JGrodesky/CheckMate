package com.checkmate.model;

/** Whether a save worked. The error message is null when it did. */
public record SaveResult(boolean saved, String error) {

    public static SaveResult ok() {
        return new SaveResult(true, null);
    }

    public static SaveResult failed(String message) {
        return new SaveResult(false, message);
    }
}
