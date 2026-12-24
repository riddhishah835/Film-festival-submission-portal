package edu.sst.filmfestivalsubmissionportal.service;

import edu.sst.filmfestivalsubmissionportal.dto.FilmmakerProfileCreateRequest;
import edu.sst.filmfestivalsubmissionportal.dto.FilmmakerProfilePatchRequest;
import edu.sst.filmfestivalsubmissionportal.dto.FilmmakerProfileReplaceRequest;
import edu.sst.filmfestivalsubmissionportal.dto.FilmmakerProfileResponse;
import edu.sst.filmfestivalsubmissionportal.entity.FilmmakerProfile;
import edu.sst.filmfestivalsubmissionportal.repository.FilmmakerProfileRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@Service
@Transactional
public class FilmmakerProfileService {

    private final FilmmakerProfileRepository repo;

    public FilmmakerProfileService(FilmmakerProfileRepository repo) {
        this.repo = repo;
    }

    public FilmmakerProfileResponse create(FilmmakerProfileCreateRequest r) {
        String email = r.email().trim().toLowerCase();
        ensureEmailFree(email, null);
        FilmmakerProfile p = new FilmmakerProfile();
        p.setName(r.name().trim());
        p.setEmail(email);
        p.setBio(r.bio());
        p.setTags(cleanTags(r.tags()));
        return toResponse(persist(p));
    }

    @Transactional(readOnly = true)
    public List<FilmmakerProfileResponse> findAll() {
        return repo.findAll().stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public FilmmakerProfileResponse findById(Long id) {
        return toResponse(get(id));
    }

    public FilmmakerProfileResponse replace(Long id, FilmmakerProfileReplaceRequest r) {
        FilmmakerProfile p = get(id);
        String email = r.email().trim().toLowerCase();
        ensureEmailFree(email, id);
        p.setName(r.name().trim());
        p.setEmail(email);
        p.setBio(r.bio());
        p.setTags(cleanTags(r.tags()));
        return toResponse(persist(p));
    }

    // PATCH rule: a field that is missing OR explicitly null is left unchanged.
    public FilmmakerProfileResponse patch(Long id, FilmmakerProfilePatchRequest r) {
        FilmmakerProfile p = get(id);
        if (r.name() != null) p.setName(r.name().trim());
        if (r.email() != null) {
            String email = r.email().trim().toLowerCase();
            ensureEmailFree(email, id);
            p.setEmail(email);
        }
        if (r.bio() != null) p.setBio(r.bio());
        if (r.tags() != null) p.setTags(cleanTags(r.tags()));
        return toResponse(persist(p));
    }

    @Transactional(readOnly = true)
    public List<FilmmakerProfileResponse> searchByTag(String tag) {
        if (tag == null || tag.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "tag must not be blank");
        }
        return repo.findDistinctByTag(tag.trim()).stream().map(this::toResponse).toList();
    }

    private FilmmakerProfile get(Long id) {
        return repo.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Profile " + id + " not found"));
    }

    private void ensureEmailFree(String email, Long selfId) {
        repo.findByEmailIgnoreCase(email)
                .filter(other -> !other.getId().equals(selfId))
                .ifPresent(other -> {
                    throw new ResponseStatusException(HttpStatus.CONFLICT, "Email already in use");
                });
    }

    // The DB unique constraint is the final guard if two requests race past ensureEmailFree.
    private FilmmakerProfile persist(FilmmakerProfile p) {
        try {
            return repo.saveAndFlush(p);
        } catch (DataIntegrityViolationException ex) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Email already in use");
        }
    }

    static Set<String> cleanTags(Set<String> tags) {
        Set<String> out = new LinkedHashSet<>();
        if (tags != null) {
            tags.forEach(t -> out.add(t.trim()));
        }
        return out;
    }

    private FilmmakerProfileResponse toResponse(FilmmakerProfile p) {
        return new FilmmakerProfileResponse(
                p.getId(), p.getName(), p.getEmail(), p.getBio(),
                new LinkedHashSet<>(p.getTags()));
    }
}