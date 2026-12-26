package com.ebookmarketplace.backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public final class BlogRequests {
    private BlogRequests() {}
    public record Post(@NotBlank @Size(max = 200) String title, @NotBlank @Size(max = 50000) String body) {}
    public record Comment(@NotBlank @Size(max = 2000) String body) {}
    public record CommentsEnabled(boolean enabled) {}
}
