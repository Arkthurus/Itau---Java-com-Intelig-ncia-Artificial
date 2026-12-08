package testflow.TestFlow.domain;

public class EntityDoesNotBelongToProjectException extends RuntimeException {
    public EntityDoesNotBelongToProjectException(
            String entityName,
            Object entityId,
            Object projectId
    ) {
        super(
                entityName + " com id " + entityId
                        + " não pertence ao projeto com id " + projectId + "."
        );
    }
}
