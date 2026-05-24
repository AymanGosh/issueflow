package com.att.tdp.issueflow.dependency;

import com.att.tdp.issueflow.dependency.dto.AddDependencyRequest;
import com.att.tdp.issueflow.dependency.dto.DependencyResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/tickets/{ticketId}/dependencies")
@RequiredArgsConstructor
public class TicketDependencyController {

    private final TicketDependencyService dependencyService;

    @PostMapping
    public ResponseEntity<DependencyResponse> addDependency(
            @PathVariable Long ticketId,
            @Valid @RequestBody AddDependencyRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(dependencyService.addDependency(ticketId, request));
    }

    @GetMapping
    public List<DependencyResponse> getDependencies(@PathVariable Long ticketId) {
        return dependencyService.getDependencies(ticketId);
    }

    @DeleteMapping("/{blockerId}")
    public ResponseEntity<Void> removeDependency(
            @PathVariable Long ticketId,
            @PathVariable Long blockerId) {
        dependencyService.removeDependency(ticketId, blockerId);
        return ResponseEntity.noContent().build();
    }
}
