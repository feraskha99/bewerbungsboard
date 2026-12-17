package io.github.feraskha99.jobspur;

import java.net.URI;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import jakarta.validation.Valid;
import org.springframework.core.env.Environment;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
public class ApplicationApi {
    private final ApplicationStore store;
    private final boolean demo;

    public ApplicationApi(ApplicationStore store, Environment env) {
        this.store = store;
        this.demo = env.matchesProfiles("demo");
    }

    @GetMapping("/config")
    Map<String, Boolean> config() {
        return Map.of("demo", demo);
    }

    @GetMapping("/applications")
    List<JobApplication> list() {
        return store.list();
    }

    @GetMapping("/applications/{id}")
    JobApplication get(@PathVariable UUID id) {
        return store.find(id).orElseThrow(ApplicationStore.NotFound::new);
    }

    @PostMapping("/applications")
    ResponseEntity<JobApplication> create(@Valid @RequestBody ApplicationDetails data) {
        JobApplication row = store.create(data);
        return ResponseEntity.created(URI.create("/api/applications/" + row.id())).body(row);
    }

    @PutMapping("/applications/{id}")
    JobApplication replace(@PathVariable UUID id, @RequestParam long version,
                           @Valid @RequestBody ApplicationDetails data) {
        return store.replace(id, version, data);
    }

    @DeleteMapping("/applications/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(@PathVariable UUID id, @RequestParam long version) {
        store.delete(id, version);
    }
}
