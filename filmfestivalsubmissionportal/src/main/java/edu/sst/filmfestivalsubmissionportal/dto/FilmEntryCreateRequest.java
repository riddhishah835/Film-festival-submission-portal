package edu.sst.filmfestivalsubmissionportal.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.util.Set;

public record FilmEntryCreateRequest(
        @NotBlank String title,
        String synopsis,
        Set<@NotBlank String> tags,
        @NotNull Long ownerId) {}