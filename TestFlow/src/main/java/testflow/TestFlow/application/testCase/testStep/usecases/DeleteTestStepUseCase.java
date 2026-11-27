package testflow.TestFlow.application.testCase.testStep.usecases;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import testflow.TestFlow.domain.EntityNotFoundException;
import testflow.TestFlow.domain.testCase.TestCaseId;
import testflow.TestFlow.domain.testCase.TestCaseRepository;
import testflow.TestFlow.domain.testCase.TestObjectField;
import testflow.TestFlow.domain.testCase.UpdateTestObjCommand;
import testflow.TestFlow.domain.testCase.testStep.TestStep;
import testflow.TestFlow.domain.testCase.testStep.TestStepDoesNotBelongToTestCaseException;
import testflow.TestFlow.domain.testCase.testStep.TestStepId;
import testflow.TestFlow.infrastructure.event.testCase.TestObjectUpdatedEvent;
import testflow.TestFlow.infrastructure.event.testCase.testStep.TestStepDeletedEvent;

import java.util.Comparator;
import java.util.UUID;

@Service
public class DeleteTestStepUseCase {
    private final TestCaseRepository testCaseRepository;
    private final ApplicationEventPublisher eventPublisher;

    public DeleteTestStepUseCase(
            TestCaseRepository testCaseRepository,
            ApplicationEventPublisher eventPublisher
    ) {
        this.testCaseRepository = testCaseRepository;
        this.eventPublisher = eventPublisher;
    }

    @Transactional
    public void execute(UUID testCaseUuid, UUID testStepUuid) {
        long startTime = System.nanoTime();
        TestCaseId testCaseId = new TestCaseId(testCaseUuid);
        TestStepId testStepId = new TestStepId(testStepUuid);

        // Confirma que o caso existe antes de consultar ou alterar seus passos.
        if (testCaseRepository.findTestCaseById(testCaseId).isEmpty()) {
            throw new EntityNotFoundException("TestCase", testCaseUuid);
        }

        // Além de existir, o passo precisa pertencer ao caso informado na rota.
        var testStep = testCaseRepository.findTestStepById(testStepId)
                .orElseThrow(() -> new EntityNotFoundException("TestStep", testStepUuid));
        if (!testStep.getTestCaseId().equals(testCaseId)) {
            throw new TestStepDoesNotBelongToTestCaseException(testStepId, testCaseId);
        }

        // Busca todos os passos vinculados ao TestCase.
        var stepsToReorder = testCaseRepository.findAllTestStepsByTestCaseId(testCaseId)
                // Cria um stream para filtrar e ordenar os passos em memória.
                .stream()
                // Mantém os passos cuja ordem é maior que a do passo excluído.
                .filter(step -> step.getStepOrder() > testStep.getStepOrder())
                // Processa em ordem crescente para preservar a sequência ao reordenar.
                .sorted(Comparator.comparingInt(TestStep::getStepOrder))
                // Materializa o resultado em uma lista para iterar após a exclusão.
                .toList();

        testCaseRepository.deleteTestStep(testStepId);

        // Desloca cada passo posterior uma posição para manter a ordem contínua.
        for (TestStep step : stepsToReorder) {
            int newOrder = step.getStepOrder() - 1;
            if (!testCaseRepository.update(new UpdateTestObjCommand(
                    step.getId().id(),
                    TestStep.class,
                    TestObjectField.STEP_ORDER,
                    Integer.toString(newOrder)
            ))) {
                throw new EntityNotFoundException("TestStep", step.getId());
            }
            long durationMs = (System.nanoTime() - startTime) / 1_000_000;
            // Registra a reordenação para auditoria e invalidação do cache após o commit.
            eventPublisher.publishEvent(new TestObjectUpdatedEvent(
                    "TestStep",
                    step.getId().id(),
                    TestObjectField.STEP_ORDER,
                    TestStep.class,
                    durationMs,
                    Integer.toString(step.getStepOrder()),
                    Integer.toString(newOrder)
            ));
        }

        long durationMs = (System.nanoTime() - startTime) / 1_000_000;
        // Publica a exclusão somente depois das alterações da operação terem sido aceitas.
        eventPublisher.publishEvent(new TestStepDeletedEvent(testStepId, testCaseId, durationMs));
    }
}
