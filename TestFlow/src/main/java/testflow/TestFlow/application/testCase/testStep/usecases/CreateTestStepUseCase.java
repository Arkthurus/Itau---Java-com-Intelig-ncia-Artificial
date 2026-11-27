package testflow.TestFlow.application.testCase.testStep.usecases;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.transaction.annotation.Transactional;
import testflow.TestFlow.application.testCase.input.UpdateTestCaseAndChildrenInput;
import testflow.TestFlow.application.testCase.testStep.input.CreateTestStepInput;
import testflow.TestFlow.domain.EntityNotFoundException;
import testflow.TestFlow.domain.testCase.InvalidTestObjectUpdateException;
import testflow.TestFlow.domain.testCase.TestCase;
import testflow.TestFlow.domain.testCase.TestCaseId;
import testflow.TestFlow.domain.testCase.TestCaseRepository;
import testflow.TestFlow.domain.testCase.testStep.TestStep;
import testflow.TestFlow.domain.testCase.testStep.TestStepId;
import testflow.TestFlow.infrastructure.event.testCase.testStep.TestStepCreatedEvent;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Transactional
public class CreateTestStepUseCase {
    private final TestCaseRepository testCaseRepository;
    private final ApplicationEventPublisher eventPublisher;

    public CreateTestStepUseCase(TestCaseRepository testCaseRepository, ApplicationEventPublisher eventPublisher) {
        this.testCaseRepository = testCaseRepository;
        this.eventPublisher = eventPublisher;
    }

    public void execute(UUID id, CreateTestStepInput input) {
        long startTime = System.nanoTime();

        TestCase testCase = testCaseRepository.findTestCaseById(new TestCaseId(id))
                .orElseThrow(() -> new EntityNotFoundException("TestCase", id));

        List<TestStep> steps = testCaseRepository.findAllTestStepsByTestCaseId(new TestCaseId(id));

        validateContinuousOrder(steps);

        Integer currentStepOrder = steps.size() + 1;

        TestStep step = new TestStep ( new TestCaseId(id),
                                       currentStepOrder,
                                       input.action(),
                                       input.expectedResult()
        );

        testCaseRepository.saveTestStep(step);

        long end = (System.nanoTime() - startTime) / 1_000_000;
        eventPublisher.publishEvent(new TestStepCreatedEvent(step.getId(), new TestCaseId(id), end));
    }

    private void validateContinuousOrder(List<TestStep> steps) {
        Set<Integer> orders = new HashSet<>();
        for (TestStep step : steps) {
            if(!orders.add(step.getStepOrder())){
                throw new InvalidTestObjectUpdateException("Test Step Order Duplicated");
            }
        }

        for (int expectedOrder = 1; expectedOrder <= steps.size(); expectedOrder++) {
            if (!orders.contains(expectedOrder)) {
                throw new InvalidTestObjectUpdateException(
                        "A ordem dos passos deve ser contínua, começando em 1."
                );
            }
        }
    }
}
