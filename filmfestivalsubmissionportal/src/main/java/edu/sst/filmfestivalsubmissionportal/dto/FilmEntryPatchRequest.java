package edu.sst.filmfestivalsubmissionportal.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import java.util.Set;

public record FilmEntryPatchRequest(
        @Pattern(regexp = ".*\\S.*", message = "must not be blank") String title,
        String synopsis,
        Set<@NotBlank String> tags,
        Long ownerId) {}