package edu.sst.filmfestivalsubmissionportal.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import java.util.Set;

public record FilmmakerProfilePatchRequest(
        @Pattern(regexp = ".*\\S.*", message = "must not be blank") String name,
        @Pattern(regexp = ".*\\S.*", message = "must not be blank") @Email String email,
        String bio,
        Set<@NotBlank String> tags) {}