package edu.sst.filmfestivalsubmissionportal.service;

import edu.sst.filmfestivalsubmissionportal.dto.FilmEntryCreateRequest;
import edu.sst.filmfestivalsubmissionportal.dto.FilmEntryPatchRequest;
import edu.sst.filmfestivalsubmissionportal.dto.FilmEntryReplaceRequest;
import edu.sst.filmfestivalsubmissionportal.dto.FilmEntryResponse;
import edu.sst.filmfestivalsubmissionportal.entity.FilmEntry;
import edu.sst.filmfestivalsubmissionportal.entity.FilmmakerProfile;
import edu.sst.filmfestivalsubmissionportal.repository.FilmEntryRepository;
import edu.sst.filmfestivalsubmissionportal.repository.FilmmakerProfileRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.LinkedHashSet;
import java.util.List;

@Service
@Transactional
public class FilmEntryService {

    private final FilmEntryRepository repo;
    private final FilmmakerProfileRepository profiles;

    public FilmEntryService(FilmEntryRepository repo, FilmmakerProfileRepository profiles) {
        this.repo = repo;
        this.profiles = profiles;
    }

    public FilmEntryResponse create(FilmEntryCreateRequest r) {
        FilmEntry e = new FilmEntry();
        e.setTitle(r.title().trim());
        e.setSynopsis(r.synopsis());
        e.setTags(FilmmakerProfileService.cleanTags(r.tags()));
        e.setOwner(owner(r.ownerId()));
        return toResponse(repo.save(e));
    }

    @Transactional(readOnly = true)
    public List<FilmEntryResponse> findAll() {
        return repo.findAll().stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public FilmEntryResponse findById(Long id) {
        return toResponse(get(id));
    }

    public FilmEntryResponse replace(Long id, FilmEntryReplaceRequest r) {
        FilmEntry e = get(id);
        e.setTitle(r.title().trim());
        e.setSynopsis(r.synopsis());
        e.setTags(FilmmakerProfileService.cleanTags(r.tags()));
        e.setOwner(owner(r.ownerId()));
        return toResponse(repo.save(e));
    }

    // PATCH rule: a field that is missing OR explicitly null is left unchanged.
    public FilmEntryResponse patch(Long id, FilmEntryPatchRequest r) {
        FilmEntry e = get(id);
        if (r.title() != null) e.setTitle(r.title().trim());
        if (r.synopsis() != null) e.setSynopsis(r.synopsis());
        if (r.tags() != null) e.setTags(FilmmakerProfileService.cleanTags(r.tags()));
        if (r.ownerId() != null) e.setOwner(owner(r.ownerId()));
        return toResponse(repo.save(e));
    }

    @Transactional(readOnly = true)
    public List<FilmEntryResponse> searchByTag(String tag) {
        if (tag == null || tag.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "tag must not be blank");
        }
        return repo.findDistinctByTag(tag.trim()).stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<FilmEntryResponse> findByOwnerId(Long ownerId) {
        owner(ownerId); // throws 404 if the profile doesn't exist
        return repo.findByOwner_Id(ownerId).stream().map(this::toResponse).toList();
    }

    private FilmEntry get(Long id) {
        return repo.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Listing " + id + " not found"));
    }

    private FilmmakerProfile owner(Long ownerId) {
        return profiles.findById(ownerId).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Owner " + ownerId + " not found"));
    }

    private FilmEntryResponse toResponse(FilmEntry e) {
        return new FilmEntryResponse(
                e.getId(), e.getTitle(), e.getSynopsis(),
                new LinkedHashSet<>(e.getTags()), e.getOwner().getId());
    }
}