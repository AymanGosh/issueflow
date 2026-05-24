package com.att.tdp.issueflow.project;

import com.att.tdp.issueflow.exception.ResourceNotFoundException;
import com.att.tdp.issueflow.project.dto.CreateProjectRequest;
import com.att.tdp.issueflow.project.dto.ProjectResponse;
import com.att.tdp.issueflow.project.dto.UpdateProjectRequest;
import com.att.tdp.issueflow.user.User;
import com.att.tdp.issueflow.user.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;

@Service
@Transactional
@RequiredArgsConstructor
public class ProjectService {

    private final ProjectRepository projectRepository;
    private final UserRepository userRepository;

    public ProjectResponse createProject(CreateProjectRequest request) {
        User owner = findUserOrThrow(request.getOwnerId());

        Project project = new Project();
        project.setName(request.getName());
        project.setDescription(request.getDescription());
        project.setOwner(owner);

        return ProjectResponse.from(projectRepository.save(project));
    }

    @Transactional(readOnly = true)
    public ProjectResponse getProjectById(Long id) {
        return ProjectResponse.from(findActiveProjectOrThrow(id));
    }

    @Transactional(readOnly = true)
    public List<ProjectResponse> getAllProjects() {
        return projectRepository.findAllByDeletedFalse().stream()
                .map(ProjectResponse::from)
                .toList();
    }

    public ProjectResponse updateProject(Long id, UpdateProjectRequest request) {
        Project project = findActiveProjectOrThrow(id);

        project.setName(request.getName());
        project.setDescription(request.getDescription());

        return ProjectResponse.from(projectRepository.save(project));
    }

    public void deleteProject(Long id) {
        Project project = findActiveProjectOrThrow(id);
        project.setDeleted(true);
        projectRepository.save(project);
    }

    private Project findActiveProjectOrThrow(Long id) {
        return projectRepository.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> new ResourceNotFoundException("Project", id));
    }

    private User findUserOrThrow(Long id) {
        return userRepository.findById(Objects.requireNonNull(id))
                .orElseThrow(() -> new ResourceNotFoundException("User", id));
    }
}
