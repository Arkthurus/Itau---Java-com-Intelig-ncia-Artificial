package testflow.TestFlow.application.project.usecases;

import org.springframework.cache.annotation.Cacheable;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import testflow.TestFlow.application.project.output.ProjectOutput;
import testflow.TestFlow.domain.EntityNotFoundException;
import testflow.TestFlow.domain.project.ProjectId;
import testflow.TestFlow.domain.project.ProjectRepository;
import testflow.TestFlow.infrastructure.event.project.ProjectViewedEvent;

@Service
public class GetProjectByIdUseCase {
    private final ProjectRepository projectRepository;
    private final ApplicationEventPublisher eventPublisher;

    public GetProjectByIdUseCase(ProjectRepository projectRepository, ApplicationEventPublisher eventPublisher) {
        this.projectRepository = projectRepository;
        this.eventPublisher = eventPublisher;
    }

    @Cacheable(value = "projects", key = "#id.id()")
    public ProjectOutput execute(ProjectId id){
        long start = System.nanoTime();
        ProjectOutput output = projectRepository.findById(id)
                .map(ProjectOutput::from)
                .orElseThrow(() -> new EntityNotFoundException("Projeto", id));

        long durationMs = (System.nanoTime() - start) / 1_000_000;

        eventPublisher.publishEvent(new ProjectViewedEvent(id, durationMs));
        return output;
    }
}
