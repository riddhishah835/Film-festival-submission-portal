package edu.sst.filmfestivalsubmissionportal.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import java.util.Set;

public record FilmmakerProfileReplaceRequest(
        @NotBlank String name,
        @NotBlank @Email String email,
        String bio,
        Set<@NotBlank String> tags) {}