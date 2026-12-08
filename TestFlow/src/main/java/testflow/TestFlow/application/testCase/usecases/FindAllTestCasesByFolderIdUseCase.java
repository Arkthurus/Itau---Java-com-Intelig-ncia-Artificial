package testflow.TestFlow.application.testCase.usecases;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import testflow.TestFlow.application.testCase.output.TestCaseSummaryOutput;
import testflow.TestFlow.domain.EntityDoesNotBelongToProjectException;
import testflow.TestFlow.domain.EntityNotFoundException;
import testflow.TestFlow.domain.folder.Folder;
import testflow.TestFlow.domain.folder.FolderId;
import testflow.TestFlow.domain.folder.FolderRepository;
import testflow.TestFlow.domain.project.ProjectId;
import testflow.TestFlow.domain.project.ProjectRepository;
import testflow.TestFlow.domain.testCase.TestCaseRepository;
import testflow.TestFlow.infrastructure.event.testCase.TestCasesListedEvent;

import java.util.List;
import java.util.UUID;

@Service
public class FindAllTestCasesByFolderIdUseCase {
    private final TestCaseRepository testCaseRepository;
    private final FolderRepository folderRepository;
    private final ProjectRepository projectRepository;
    private final ApplicationEventPublisher eventPublisher;

    public FindAllTestCasesByFolderIdUseCase(TestCaseRepository testCaseRepository, FolderRepository folderRepository, ProjectRepository projectRepository, ApplicationEventPublisher eventPublisher) {
        this.testCaseRepository = testCaseRepository;
        this.folderRepository = folderRepository;
        this.projectRepository = projectRepository;
        this.eventPublisher = eventPublisher;
    }

    public List<TestCaseSummaryOutput> execute(ProjectId projectId, FolderId folderId) {
        long startTime = System.nanoTime();

        projectRepository.findById(projectId)
                .orElseThrow(() -> new EntityNotFoundException("Projeto", projectId));

        Folder folder = folderRepository.findById(folderId)
                .orElseThrow(() -> new EntityNotFoundException("Pasta", folderId));

        if (!folder.getProjectId().equals(projectId)) {
            throw new EntityDoesNotBelongToProjectException("Pasta", folder.getId(), projectId);
        }

        List<TestCaseSummaryOutput> testCases = testCaseRepository.findAllTestCasesByFolderId(folder.getId())
                .stream()
                .map(tc -> new TestCaseSummaryOutput(
                        tc.getId().id().toString(),
                        tc.getName()
                )).toList();

        long durationMs = (System.nanoTime() - startTime) / 1_000_000;
        eventPublisher.publishEvent(new TestCasesListedEvent(testCases.size(), durationMs));

        return testCases;
    }
}
