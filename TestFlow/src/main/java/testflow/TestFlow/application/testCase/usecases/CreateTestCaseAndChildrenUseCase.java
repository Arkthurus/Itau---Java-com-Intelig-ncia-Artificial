package testflow.TestFlow.application.testCase.usecases;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import testflow.TestFlow.application.testCase.input.CreateTestCaseInput;
import testflow.TestFlow.application.testCase.output.TestCaseOutput;
import testflow.TestFlow.application.testCase.testStep.input.CreateTestStepInput;
import testflow.TestFlow.domain.EntityNotFoundException;
import testflow.TestFlow.domain.folder.Folder;
import testflow.TestFlow.domain.folder.FolderId;
import testflow.TestFlow.domain.folder.FolderRepository;
import testflow.TestFlow.domain.project.ProjectId;
import testflow.TestFlow.domain.project.ProjectRepository;
import testflow.TestFlow.domain.testCase.TestCase;
import testflow.TestFlow.domain.testCase.TestCaseFolderMismatchException;
import testflow.TestFlow.domain.testCase.TestCaseRepository;
import testflow.TestFlow.domain.testCase.testStep.TestStep;
import testflow.TestFlow.infrastructure.event.testCase.TestCaseCreatedEvent;
import testflow.TestFlow.infrastructure.event.testCase.testStep.TestStepCreatedEvent;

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
    public TestCaseOutput execute(ProjectId projectId, FolderId folderId, CreateTestCaseInput input) {
        long startTime = System.nanoTime();

        projectRepository.findById(projectId)
                .orElseThrow(() -> new EntityNotFoundException("Projeto", projectId));

        Folder folder = folderRepository.findById(folderId)
                .orElseThrow(() -> new EntityNotFoundException("Pasta", folderId));

        // 1. Criar o TestCase em memória.
        TestCase testCase = new TestCase(
                input.name(),
                projectId,
                folderId,
                input.objective(),
                input.preconditions()
        );

        if (!projectId.equals(folder.getProjectId())) {
            throw new TestCaseFolderMismatchException(testCase.getId(), folderId);
        }

        // 2. Adicionar os steps à lista dele(loop em memoria).
        for(CreateTestStepInput step : input.steps()){
            testCase.addStep(step.action(), step.expectedResult());
        }

        // 3. Persistir o TestCase uma vez.
        TestCase saved = testCaseRepository.saveTestCase(testCase);

        // 4. Persistir os steps(loop persistencia).
        for (TestStep step : testCase.getSteps()){
            long stepStartTime = System.nanoTime();
            testCaseRepository.saveTestStep(step);
            long stepDurationMs = (System.nanoTime() - stepStartTime) / 1_000_000;
            eventPublisher.publishEvent(new TestStepCreatedEvent(step.getId(), testCase.getId(), stepDurationMs));
        }
        long durationMs = (System.nanoTime() - startTime) / 1_000_000;
        eventPublisher.publishEvent(new TestCaseCreatedEvent(saved.getId(), durationMs));

        return TestCaseOutput.from(testCase);
    }
}
