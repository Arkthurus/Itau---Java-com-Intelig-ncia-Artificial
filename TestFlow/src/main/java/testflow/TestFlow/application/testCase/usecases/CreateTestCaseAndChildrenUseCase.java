package testflow.TestFlow.application.testCase.usecases;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import testflow.TestFlow.application.testCase.input.CreateTestCaseInput;
import testflow.TestFlow.domain.EntityNotFoundException;
import testflow.TestFlow.domain.folder.Folder;
import testflow.TestFlow.domain.folder.FolderRepository;
import testflow.TestFlow.domain.project.ProjectRepository;
import testflow.TestFlow.domain.testCase.TestCase;
import testflow.TestFlow.domain.testCase.TestCaseFolderMismatchException;
import testflow.TestFlow.domain.testCase.TestCaseRepository;
import testflow.TestFlow.infrastructure.event.testCase.TestCaseCreatedEvent;

@Service
public class CreateTestCaseAndChildrenUseCase {
    private final TestCaseRepository testCaseRepository;
    private final ProjectRepository projectRepository;
    private final FolderRepository folderRepository;
    private final ApplicationEventPublisher eventPublisher;

    public CreateTestCaseAndChildrenUseCase(
            TestCaseRepository testCaseRepository,
            ProjectRepository projectRepository,
            FolderRepository folderRepository,
            ApplicationEventPublisher eventPublisher
    ) {
        this.testCaseRepository = testCaseRepository;
        this.projectRepository = projectRepository;
        this.folderRepository = folderRepository;
        this.eventPublisher = eventPublisher;
    }

    @Transactional
    public void execute(CreateTestCaseInput input) {
        long startTime = System.nanoTime();

        projectRepository.findById(input.projectId())
                .orElseThrow(() -> new EntityNotFoundException("Projeto", input.projectId()));

        Folder folder = folderRepository.findById(input.folderId())
                .orElseThrow(() -> new EntityNotFoundException("Pasta", input.folderId()));

        TestCase testCase = new TestCase(
                input.name(),
                input.projectId(),
                input.folderId(),
                input.objective(),
                input.preconditions()
        );
//        1. Criar o TestCase em memória.
//        2. Adicionar os steps à lista dele.
//        3. Persistir o TestCase uma vez.
//        4. Persistir os steps.
        if (!input.projectId().equals(folder.getProjectId())) {
            throw new TestCaseFolderMismatchException(testCase.getId(), input.folderId());
        }

        TestCase saved = testCaseRepository.saveTestCase(testCase);
        long durationMs = (System.nanoTime() - startTime) / 1_000_000;
        eventPublisher.publishEvent(new TestCaseCreatedEvent(saved.getId(), durationMs));
    }
}
