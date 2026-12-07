package testflow.TestFlow.application.testCase.usecases;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;
import testflow.TestFlow.application.testCase.input.CreateTestCaseInput;
import testflow.TestFlow.application.testCase.testStep.input.CreateTestStepInput;
import testflow.TestFlow.domain.EntityNotFoundException;
import testflow.TestFlow.domain.folder.Folder;
import testflow.TestFlow.domain.folder.FolderId;
import testflow.TestFlow.domain.folder.FolderRepository;
import testflow.TestFlow.domain.project.Project;
import testflow.TestFlow.domain.project.ProjectId;
import testflow.TestFlow.domain.project.ProjectRepository;
import testflow.TestFlow.domain.testCase.TestCaseFolderMismatchException;
import testflow.TestFlow.domain.testCase.TestCaseRepository;
import testflow.TestFlow.infrastructure.event.testCase.TestCaseCreatedEvent;
import testflow.TestFlow.infrastructure.event.testCase.testStep.TestStepCreatedEvent;

import java.util.List;
import java.util.Optional;
import java.util.Objects;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class CreateTestCaseUseCaseTestAndChildren {
    private TestCaseRepository testCaseRepository;
    private ProjectRepository projectRepository;
    private FolderRepository folderRepository;
    private ApplicationEventPublisher eventPublisher;
    private CreateTestCaseAndChildrenUseCase useCase;

    @BeforeEach
    void setUp() {
        testCaseRepository = mock(TestCaseRepository.class);
        projectRepository = mock(ProjectRepository.class);
        folderRepository = mock(FolderRepository.class);
        eventPublisher = mock(ApplicationEventPublisher.class);
        useCase = new CreateTestCaseAndChildrenUseCase(
                testCaseRepository,
                projectRepository,
                folderRepository,
                eventPublisher
        );
    }

    @Test
    void createsTestCaseWhenProjectAndFolderBelongTogether() {
        ProjectId projectId = new ProjectId();
        FolderId folderId = new FolderId();
        when(projectRepository.findById(projectId)).thenReturn(Optional.of(new Project(projectId, "Projeto")));
        when(folderRepository.findById(folderId))
                .thenReturn(Optional.of(new Folder(folderId, "Pasta", projectId, null)));
        when(testCaseRepository.saveTestCase(org.mockito.ArgumentMatchers.any()))
                .thenAnswer(invocation -> invocation.getArgument(0));

        useCase.execute(projectId, folderId, input());

        verify(testCaseRepository).saveTestCase(argThat(testCase ->
                testCase.getName().equals("Caso de teste")
                        && testCase.getProjectId().equals(projectId)
                        && testCase.getFolderId().equals(folderId)
                        && Objects.equals(testCase.getObjective(), "Objetivo do caso")
                        && Objects.equals(testCase.getPreconditions(), "Pré-condições")
        ));
        verify(eventPublisher).publishEvent(argThat((Object event) ->
                event instanceof TestCaseCreatedEvent createdEvent
                        && createdEvent.durationMs() >= 0
        ));
    }

    @Test
    void createsCaseWithoutStepsWhenTheListIsEmpty() {
        ProjectId projectId = new ProjectId();
        FolderId folderId = new FolderId();
        when(projectRepository.findById(projectId)).thenReturn(Optional.of(new Project(projectId, "Projeto")));
        when(folderRepository.findById(folderId))
                .thenReturn(Optional.of(new Folder(folderId, "Pasta", projectId, null)));
        when(testCaseRepository.saveTestCase(org.mockito.ArgumentMatchers.any()))
                .thenAnswer(invocation -> invocation.getArgument(0));

        useCase.execute(projectId, folderId, new CreateTestCaseInput(
                "Caso sem passos", null, null, List.of()
        ));

        verify(testCaseRepository).saveTestCase(argThat(testCase -> testCase.getSteps().isEmpty()));
        verify(testCaseRepository, never()).saveTestStep(org.mockito.ArgumentMatchers.any());
        verify(eventPublisher).publishEvent(org.mockito.ArgumentMatchers.any(TestCaseCreatedEvent.class));
        verify(eventPublisher, never()).publishEvent(org.mockito.ArgumentMatchers.any(TestStepCreatedEvent.class));
    }

    @Test
    void createsStepsInListOrderAndPublishesStepEventsAfterEachSave() {
        ProjectId projectId = new ProjectId();
        FolderId folderId = new FolderId();
        when(projectRepository.findById(projectId)).thenReturn(Optional.of(new Project(projectId, "Projeto")));
        when(folderRepository.findById(folderId))
                .thenReturn(Optional.of(new Folder(folderId, "Pasta", projectId, null)));
        when(testCaseRepository.saveTestCase(org.mockito.ArgumentMatchers.any()))
                .thenAnswer(invocation -> invocation.getArgument(0));

        useCase.execute(projectId, folderId, new CreateTestCaseInput(
                "Caso com passos",
                null,
                null,
                List.of(
                        new CreateTestStepInput("Executar a primeira ação", "Obter o primeiro resultado"),
                        new CreateTestStepInput("Executar a segunda ação", "Obter o segundo resultado")
                )
        ));

        verify(testCaseRepository).saveTestCase(argThat(testCase ->
                testCase.getSteps().size() == 2
                        && testCase.getSteps().get(0).getStepOrder() == 1
                        && testCase.getSteps().get(1).getStepOrder() == 2
                        && testCase.getSteps().get(0).getTestCaseId().equals(testCase.getId())
                        && testCase.getSteps().get(1).getTestCaseId().equals(testCase.getId())
        ));
        verify(testCaseRepository, times(2)).saveTestStep(org.mockito.ArgumentMatchers.any());
        verify(eventPublisher, times(2)).publishEvent(
                org.mockito.ArgumentMatchers.any(TestStepCreatedEvent.class)
        );
        verify(eventPublisher).publishEvent(org.mockito.ArgumentMatchers.any(TestCaseCreatedEvent.class));
    }

    @Test
    void doesNotPublishCaseCreatedEventWhenStepPersistenceFails() {
        ProjectId projectId = new ProjectId();
        FolderId folderId = new FolderId();
        when(projectRepository.findById(projectId)).thenReturn(Optional.of(new Project(projectId, "Projeto")));
        when(folderRepository.findById(folderId))
                .thenReturn(Optional.of(new Folder(folderId, "Pasta", projectId, null)));
        when(testCaseRepository.saveTestCase(org.mockito.ArgumentMatchers.any()))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(testCaseRepository.saveTestStep(org.mockito.ArgumentMatchers.any()))
                .thenThrow(new IllegalStateException("falha ao persistir step"));

        assertThrows(IllegalStateException.class, () -> useCase.execute(projectId, folderId, new CreateTestCaseInput(
                "Caso com falha",
                null,
                null,
                List.of(new CreateTestStepInput(
                        "Executar uma ação válida", "Obter um resultado válido"
                ))
        )));

        verify(testCaseRepository).saveTestCase(org.mockito.ArgumentMatchers.any());
        verify(testCaseRepository).saveTestStep(org.mockito.ArgumentMatchers.any());
        verify(eventPublisher, never()).publishEvent(org.mockito.ArgumentMatchers.any(TestCaseCreatedEvent.class));
    }

    @Test
    void allowsOptionalObjectiveAndPreconditionsToBeNull() {
        ProjectId projectId = new ProjectId();
        FolderId folderId = new FolderId();
        when(projectRepository.findById(projectId)).thenReturn(Optional.of(new Project(projectId, "Projeto")));
        when(folderRepository.findById(folderId))
                .thenReturn(Optional.of(new Folder(folderId, "Pasta", projectId, null)));
        when(testCaseRepository.saveTestCase(org.mockito.ArgumentMatchers.any()))
                .thenAnswer(invocation -> invocation.getArgument(0));

        useCase.execute(projectId, folderId, new CreateTestCaseInput("Caso de teste", null, null, List.of()));

        verify(testCaseRepository).saveTestCase(argThat(testCase ->
                testCase.getObjective() == null && testCase.getPreconditions() == null
        ));
        verify(eventPublisher).publishEvent(org.mockito.ArgumentMatchers.any(TestCaseCreatedEvent.class));
    }

    @Test
    void reportsMissingProjectWithoutLookingUpFolderOrSaving() {
        ProjectId projectId = new ProjectId();
        FolderId folderId = new FolderId();
        when(projectRepository.findById(projectId)).thenReturn(Optional.empty());

        assertThrows(EntityNotFoundException.class, () -> useCase.execute(projectId, folderId, input()));

        verify(folderRepository, never()).findById(org.mockito.ArgumentMatchers.any());
        verify(testCaseRepository, never()).saveTestCase(org.mockito.ArgumentMatchers.any());
        verify(eventPublisher, never()).publishEvent(org.mockito.ArgumentMatchers.any(Object.class));
    }

    @Test
    void reportsMissingFolderWithoutSaving() {
        ProjectId projectId = new ProjectId();
        FolderId folderId = new FolderId();
        when(projectRepository.findById(projectId)).thenReturn(Optional.of(new Project(projectId, "Projeto")));
        when(folderRepository.findById(folderId)).thenReturn(Optional.empty());

        assertThrows(EntityNotFoundException.class, () -> useCase.execute(projectId, folderId, input()));

        verify(testCaseRepository, never()).saveTestCase(org.mockito.ArgumentMatchers.any());
        verify(eventPublisher, never()).publishEvent(org.mockito.ArgumentMatchers.any(Object.class));
    }

    @Test
    void rejectsFolderFromAnotherProjectWithoutSaving() {
        ProjectId projectId = new ProjectId();
        FolderId folderId = new FolderId();
        ProjectId differentProjectId = new ProjectId();
        when(projectRepository.findById(projectId)).thenReturn(Optional.of(new Project(projectId, "Projeto")));
        when(folderRepository.findById(folderId))
                .thenReturn(Optional.of(new Folder(folderId, "Pasta", differentProjectId, null)));

        assertThrows(TestCaseFolderMismatchException.class,
                () -> useCase.execute(projectId, folderId, input()));

        verify(testCaseRepository, never()).saveTestCase(org.mockito.ArgumentMatchers.any());
        verify(eventPublisher, never()).publishEvent(org.mockito.ArgumentMatchers.any(Object.class));
    }

    private static CreateTestCaseInput input() {
        return new CreateTestCaseInput(
                "Caso de teste",
                "Objetivo do caso",
                "Pré-condições",
                List.of()
        );
    }
}
