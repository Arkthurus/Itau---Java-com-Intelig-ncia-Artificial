package testflow.TestFlow.application.testCase.usecases;

import jakarta.transaction.Transactional;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import testflow.TestFlow.application.testCase.output.TestCaseOutput;
import testflow.TestFlow.domain.EntityNotFoundException;
import testflow.TestFlow.domain.folder.Folder;
import testflow.TestFlow.domain.folder.FolderId;
import testflow.TestFlow.domain.folder.FolderProjectMismatchException;
import testflow.TestFlow.domain.folder.FolderRepository;
import testflow.TestFlow.domain.project.ProjectId;
import testflow.TestFlow.domain.project.ProjectRepository;
import testflow.TestFlow.domain.testCase.TestCase;
import testflow.TestFlow.domain.testCase.TestCaseId;
import testflow.TestFlow.domain.testCase.TestCaseLocationMismatchException;
import testflow.TestFlow.domain.testCase.TestCaseRepository;
import testflow.TestFlow.infrastructure.event.testCase.TestCaseMovedEvent;

import java.util.List;

@Service
public class MoveTestCaseUseCase {
    private final TestCaseRepository testCaseRepository;
    private final ProjectRepository projectRepository;
    private final FolderRepository folderRepository;
    private final ApplicationEventPublisher eventPublisher;

    public MoveTestCaseUseCase(TestCaseRepository testCaseRepository, ProjectRepository projectRepository, FolderRepository folderRepository, ApplicationEventPublisher eventPublisher) {
        this.testCaseRepository = testCaseRepository;
        this.projectRepository = projectRepository;
        this.folderRepository = folderRepository;
        this.eventPublisher = eventPublisher;
    }

    @Transactional
    public TestCaseOutput execute (
                                    ProjectId projectId,
                                    FolderId folderId,
                                    TestCaseId testCaseid,
                                    FolderId newFolderId
    ){
        long startTime = System.nanoTime();

        projectRepository.findById(projectId)
                .orElseThrow(() -> new EntityNotFoundException("Projeto", projectId));

        Folder folder = folderRepository.findById(folderId)
                .orElseThrow(() -> new EntityNotFoundException("Pasta", folderId));

        Folder newFolder = folderRepository.findById(newFolderId)
                .orElseThrow(() -> new EntityNotFoundException("Pasta", newFolderId));

        TestCase testCase = testCaseRepository.findTestCaseById(testCaseid)
                .orElseThrow(() -> new EntityNotFoundException("Caso de Teste", testCaseid));



        //Verifica se projectId e Folder recebidos pertecem ao TestCase
        if (!testCase.getFolderId().equals(folderId)
                || !testCase.getProjectId().equals(projectId)) {
            throw new TestCaseLocationMismatchException(testCaseid, folderId, projectId);
        }

        //Verifica se a pasta alvo e a pasta atual pertencem ao mesmo projeto
        if (!newFolder.getProjectId().equals(folder.getProjectId())) {
            throw new FolderProjectMismatchException(
                    newFolder.getName(),
                    newFolder.getProjectId(),
                    folder.getName(),
                    folder.getProjectId()
            );
        }

        //Verifica se o projeto da URL corresponde ao projeto da pasta destino
        if (!projectId.equals(newFolder.getProjectId())) {
            throw new FolderProjectMismatchException(
                    newFolder.getName(),
                    newFolder.getProjectId(),
                    folder.getName(),
                    folder.getProjectId()
            );
        }

        //Verifica se o id folder atual é o mesmo do novo
        if (folderId.equals(newFolderId)) {
            List<TestCaseOutput.TestStepOutput> steps = testCaseRepository.findAllTestStepsByTestCaseId(testCaseid)
                    .stream()
                    .map(step -> new TestCaseOutput.TestStepOutput(
                                    step.getId().id().toString(),
                                    step.getStepOrder(),
                                    step.getAction(),
                                    step.getExpectedResult()
                            )
                    ).toList();

            return new TestCaseOutput(
                    testCaseid.id().toString(),
                    projectId.id().toString(),
                    newFolderId.id().toString(),
                    testCase.getName(),
                    testCase.getObjective(),
                    testCase.getPreconditions(),
                    steps
            );
        }

        if (!testCaseRepository.moveTestCaseToOtherFolder(testCaseid, newFolderId)){
            throw new EntityNotFoundException("Caso de Teste", testCaseid);
        }

        //TestCase com valores atualizados do banco
        testCase = testCaseRepository.findTestCaseById(testCaseid)
                .orElseThrow(() -> new EntityNotFoundException("Caso de Teste", testCaseid));

        List<TestCaseOutput.TestStepOutput> steps = testCaseRepository.findAllTestStepsByTestCaseId(testCaseid)
                .stream()
                .map(step -> new TestCaseOutput.TestStepOutput(
                        step.getId().id().toString(),
                        step.getStepOrder(),
                        step.getAction(),
                        step.getExpectedResult()
                        )
                ).toList();

        TestCaseOutput movedTestCase = new TestCaseOutput(
                testCaseid.id().toString(),
                projectId.id().toString(),
                newFolderId.id().toString(),
                testCase.getName(),
                testCase.getObjective(),
                testCase.getPreconditions(),
                steps
        );
        long duration = (System.nanoTime() - startTime) / 1_000_000;
        eventPublisher.publishEvent(new TestCaseMovedEvent(
                testCase.getName(),
                testCaseid,
                folder.getName(),
                folderId,
                newFolder.getName(),
                newFolderId,
                duration
        ));
        return movedTestCase;
    }
}
