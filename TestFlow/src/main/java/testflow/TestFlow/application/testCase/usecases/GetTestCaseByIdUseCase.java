package testflow.TestFlow.application.testCase.usecases;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import testflow.TestFlow.application.testCase.output.TestCaseOutput;
import testflow.TestFlow.domain.EntityNotFoundException;
import testflow.TestFlow.domain.testCase.TestCase;
import testflow.TestFlow.domain.testCase.TestCaseId;
import testflow.TestFlow.domain.testCase.TestCaseRepository;
import testflow.TestFlow.domain.testCase.testStep.TestStep;
import testflow.TestFlow.infrastructure.event.testCase.TestCaseViewedEvent;

import java.util.Comparator;
import java.util.List;

@Service
public class GetTestCaseByIdUseCase {
    private final TestCaseRepository testCaseRepository;
    private final ApplicationEventPublisher eventPublisher;

    public GetTestCaseByIdUseCase(
            TestCaseRepository testCaseRepository,
            ApplicationEventPublisher eventPublisher
    ) {
        this.testCaseRepository = testCaseRepository;
        this.eventPublisher = eventPublisher;
    }

    @Transactional(readOnly = true)
    public TestCaseOutput execute(TestCaseId testCaseId) {
        long startTime = System.nanoTime();

        TestCase testCase = testCaseRepository.findTestCaseById(testCaseId)
                .orElseThrow(() -> new EntityNotFoundException("Caso de Teste", testCaseId));

        List<TestCaseOutput.TestStepOutput> steps = testCaseRepository
                .findAllTestStepsByTestCaseId(testCaseId)
                .stream()
                .sorted(Comparator.comparingInt(TestStep::getStepOrder))
                .map(step -> new TestCaseOutput.TestStepOutput(
                        step.getId().id().toString(),
                        step.getStepOrder(),
                        step.getAction(),
                        step.getExpectedResult()
                ))
                .toList();

        TestCaseOutput output = new TestCaseOutput(
                testCase.getId().id().toString(),
                testCase.getProjectId().id().toString(),
                testCase.getFolderId().id().toString(),
                testCase.getName(),
                testCase.getObjective(),
                testCase.getPreconditions(),
                steps
        );

        long durationMs = (System.nanoTime() - startTime) / 1_000_000;
        eventPublisher.publishEvent(new TestCaseViewedEvent(testCaseId, durationMs));

        return output;
    }
}
