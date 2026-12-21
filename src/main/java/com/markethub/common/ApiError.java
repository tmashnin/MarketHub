package com.markethub.common;

import java.time.Instant;
import java.util.Map;

public record ApiError(Instant timestamp, int status, String error, String code, String message, Map<String, String> details) {}
