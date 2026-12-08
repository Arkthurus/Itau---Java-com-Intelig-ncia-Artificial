package testflow.TestFlow.application.testCase.usecases;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;
import testflow.TestFlow.domain.EntityNotFoundException;
import testflow.TestFlow.domain.folder.Folder;
import testflow.TestFlow.domain.folder.FolderId;
import testflow.TestFlow.domain.folder.FolderProjectMismatchException;
import testflow.TestFlow.domain.folder.FolderRepository;
import testflow.TestFlow.domain.project.Project;
import testflow.TestFlow.domain.project.ProjectId;
import testflow.TestFlow.domain.project.ProjectRepository;
import testflow.TestFlow.domain.testCase.TestCase;
import testflow.TestFlow.domain.testCase.TestCaseId;
import testflow.TestFlow.domain.testCase.TestCaseLocationMismatchException;
import testflow.TestFlow.domain.testCase.TestCaseRepository;
import testflow.TestFlow.domain.testCase.testStep.TestStep;
import testflow.TestFlow.domain.testCase.testStep.TestStepId;
import testflow.TestFlow.infrastructure.event.testCase.TestCaseMovedEvent;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class MoveTestCaseUseCaseTest {
    private ProjectRepository projectRepository;
    private FolderRepository folderRepository;
    private TestCaseRepository testCaseRepository;
    private ApplicationEventPublisher eventPublisher;
    private MoveTestCaseUseCase useCase;

    private ProjectId projectId;
    private FolderId sourceFolderId;
    private FolderId targetFolderId;
    private TestCaseId testCaseId;
    private Folder sourceFolder;
    private Folder targetFolder;
    private TestCase sourceTestCase;

    @BeforeEach
    void setUp() {
        projectRepository = mock(ProjectRepository.class);
        folderRepository = mock(FolderRepository.class);
        testCaseRepository = mock(TestCaseRepository.class);
        eventPublisher = mock(ApplicationEventPublisher.class);
        useCase = new MoveTestCaseUseCase(
                testCaseRepository,
                projectRepository,
                folderRepository,
                eventPublisher
        );

        projectId = new ProjectId();
        sourceFolderId = new FolderId();
        targetFolderId = new FolderId();
        testCaseId = new TestCaseId();
        sourceFolder = new Folder(sourceFolderId, "Origem", projectId, null);
        targetFolder = new Folder(targetFolderId, "Destino", projectId, null);
        sourceTestCase = testCase(testCaseId, projectId, sourceFolderId);

        when(projectRepository.findById(projectId)).thenReturn(Optional.of(mock(Project.class)));
        when(folderRepository.findById(sourceFolderId)).thenReturn(Optional.of(sourceFolder));
        when(folderRepository.findById(targetFolderId)).thenReturn(Optional.of(targetFolder));
        when(testCaseRepository.findTestCaseById(testCaseId)).thenReturn(Optional.of(sourceTestCase));
        when(testCaseRepository.findAllTestStepsByTestCaseId(testCaseId)).thenReturn(List.of());
    }

    @Test
    void movesTestCaseAndReturnsItWithStepsAndPublishesEvent() {
        TestCase movedTestCase = testCase(testCaseId, projectId, targetFolderId);
        TestStep step = new TestStep(
                new TestStepId(UUID.randomUUID()),
                testCaseId,
                1,
                "Abrir a página inicial",
                "A página inicial deve carregar"
        );
        when(testCaseRepository.moveTestCaseToOtherFolder(testCaseId, targetFolderId)).thenReturn(true);
        when(testCaseRepository.findTestCaseById(testCaseId))
                .thenReturn(Optional.of(sourceTestCase), Optional.of(movedTestCase));
        when(testCaseRepository.findAllTestStepsByTestCaseId(testCaseId)).thenReturn(List.of(step));

        var output = useCase.execute(projectId, sourceFolderId, testCaseId, targetFolderId);

        assertEquals(testCaseId.id().toString(), output.id());
        assertEquals(projectId.id().toString(), output.projectId());
        assertEquals(targetFolderId.id().toString(), output.folderId());
        assertEquals("Caso de teste", output.name());
        assertEquals(1, output.steps().size());
        assertEquals(step.getId().id().toString(), output.steps().getFirst().id());
        verify(testCaseRepository).moveTestCaseToOtherFolder(testCaseId, targetFolderId);
        verify(eventPublisher).publishEvent(any(TestCaseMovedEvent.class));
    }

    @Test
    void returnsCurrentTestCaseWithoutMovingOrPublishingWhenTargetIsCurrentFolder() {
        when(folderRepository.findById(sourceFolderId)).thenReturn(Optional.of(sourceFolder));

        var output = useCase.execute(projectId, sourceFolderId, testCaseId, sourceFolderId);

        assertEquals(sourceFolderId.id().toString(), output.folderId());
        verify(testCaseRepository, never()).moveTestCaseToOtherFolder(any(), any());
        verify(eventPublisher, never()).publishEvent(any());
    }

    @Test
    void rejectsTestCaseWhenUrlProjectDoesNotMatch() {
        ProjectId otherProjectId = new ProjectId();
        when(projectRepository.findById(otherProjectId)).thenReturn(Optional.of(mock(Project.class)));

        assertThrows(TestCaseLocationMismatchException.class,
                () -> useCase.execute(otherProjectId, sourceFolderId, testCaseId, targetFolderId));
        verify(testCaseRepository, never()).moveTestCaseToOtherFolder(any(), any());
    }

    @Test
    void rejectsTestCaseWhenUrlFolderDoesNotMatch() {
        FolderId otherFolderId = new FolderId();
        Folder otherFolder = new Folder(otherFolderId, "Outra origem", projectId, null);
        when(folderRepository.findById(otherFolderId)).thenReturn(Optional.of(otherFolder));

        assertThrows(TestCaseLocationMismatchException.class,
                () -> useCase.execute(projectId, otherFolderId, testCaseId, targetFolderId));
        verify(testCaseRepository, never()).moveTestCaseToOtherFolder(any(), any());
    }

    @Test
    void rejectsTargetFolderFromAnotherProject() {
        ProjectId otherProjectId = new ProjectId();
        Folder otherProjectFolder = new Folder(targetFolderId, "Destino", otherProjectId, null);
        when(folderRepository.findById(targetFolderId)).thenReturn(Optional.of(otherProjectFolder));

        assertThrows(FolderProjectMismatchException.class,
                () -> useCase.execute(projectId, sourceFolderId, testCaseId, targetFolderId));
        verify(testCaseRepository, never()).moveTestCaseToOtherFolder(any(), any());
    }

    @Test
    void rejectsWhenProjectDoesNotExist() {
        when(projectRepository.findById(projectId)).thenReturn(Optional.empty());

        assertThrows(EntityNotFoundException.class,
                () -> useCase.execute(projectId, sourceFolderId, testCaseId, targetFolderId));
        verify(folderRepository, never()).findById(any());
    }

    @Test
    void rejectsWhenSourceFolderDoesNotExist() {
        when(folderRepository.findById(sourceFolderId)).thenReturn(Optional.empty());

        assertThrows(EntityNotFoundException.class,
                () -> useCase.execute(projectId, sourceFolderId, testCaseId, targetFolderId));
        verify(testCaseRepository, never()).moveTestCaseToOtherFolder(any(), any());
    }

    @Test
    void rejectsWhenTargetFolderDoesNotExist() {
        when(folderRepository.findById(targetFolderId)).thenReturn(Optional.empty());

        assertThrows(EntityNotFoundException.class,
                () -> useCase.execute(projectId, sourceFolderId, testCaseId, targetFolderId));
        verify(testCaseRepository, never()).moveTestCaseToOtherFolder(any(), any());
    }

    @Test
    void rejectsWhenTestCaseDoesNotExist() {
        when(testCaseRepository.findTestCaseById(testCaseId)).thenReturn(Optional.empty());

        assertThrows(EntityNotFoundException.class,
                () -> useCase.execute(projectId, sourceFolderId, testCaseId, targetFolderId));
        verify(testCaseRepository, never()).moveTestCaseToOtherFolder(any(), any());
    }

    @Test
    void reportsTestCaseAsMissingWhenRepositoryMoveFails() {
        when(testCaseRepository.moveTestCaseToOtherFolder(testCaseId, targetFolderId)).thenReturn(false);

        EntityNotFoundException exception = assertThrows(EntityNotFoundException.class,
                () -> useCase.execute(projectId, sourceFolderId, testCaseId, targetFolderId));

        assertEquals("Caso de Teste com id " + testCaseId + " não encontrado.", exception.getMessage());
        verify(eventPublisher, never()).publishEvent(any());
    }

    private static TestCase testCase(TestCaseId id, ProjectId projectId, FolderId folderId) {
        return new TestCase(
                id,
                "Caso de teste",
                projectId,
                folderId,
                "Objetivo do caso",
                "Pré-condições do caso",
                List.of()
        );
    }
}
