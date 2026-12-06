package com.rovepass.dto;

public record ErrorResponse(int status, String error, String message) {
}
