package com.checkmate.model;

/** Outcome of a save. {@code error} is optional (null when saved). */
public record SaveResult(boolean saved, String error) {
}
