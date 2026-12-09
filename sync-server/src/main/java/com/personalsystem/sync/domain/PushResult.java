package com.personalsystem.sync.domain;

/** stored: newer and now kept. ignored: older than what the server had. cursor: the latest seq. */
public record PushResult(int stored, int ignored, long cursor) {
}