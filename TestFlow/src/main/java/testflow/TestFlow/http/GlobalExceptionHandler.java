package testflow.TestFlow.http;

import org.springframework.http.HttpStatus;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import testflow.TestFlow.domain.EntityDoesNotBelongToProjectException;
import testflow.TestFlow.domain.EntityNotFoundException;
import testflow.TestFlow.domain.folder.*;
import testflow.TestFlow.domain.project.ProjectAlreadyExistException;
import testflow.TestFlow.domain.testCase.InvalidTestObjectUpdateException;
import testflow.TestFlow.domain.testCase.TestCaseLocationMismatchException;
import testflow.TestFlow.domain.testCase.testStep.TestStepDoesNotBelongToTestCaseException;

import java.util.HashMap;
import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {
    @ExceptionHandler({
            EntityNotFoundException.class,
            EntityDoesNotBelongToProjectException.class
    })
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public String handleEntityNotFoundException(RuntimeException exception) {
        return exception.getMessage();
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public Map<String, String> handleValidationException(
            MethodArgumentNotValidException ex) {

        Map<String, String> errors = new HashMap<>();

        ex.getBindingResult().getAllErrors().forEach((error) -> {
            String fieldName = ((FieldError) error).getField();
            String errorMessage = error.getDefaultMessage();
            errors.put(fieldName, errorMessage);
        });

        return errors;
    }

    //Folder Exceptions
    @ExceptionHandler({
            FolderProjectMismatchException.class,
            FolderMoveWouldCreateCycleException.class
    })
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public String handleInvalidFolderOperation(RuntimeException ex) {
        return ex.getMessage();
    }

    @ExceptionHandler(FolderAlreadyExistsExcepiton.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public String handleFolderAlreadyExists(FolderAlreadyExistsExcepiton ex) {
        return ex.getMessage();
    }

    //========================================================================================

    //Project Exceptions
    @ExceptionHandler(ProjectAlreadyExistException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public String handleProjectAlreadyExists(ProjectAlreadyExistException ex){ return ex.getMessage();}

    @ExceptionHandler(TestCaseLocationMismatchException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public String handleTestCaseLocationMismatch(TestCaseLocationMismatchException ex) {
        return ex.getMessage();
    }

    @ExceptionHandler({
            InvalidTestObjectUpdateException.class,
            TestStepDoesNotBelongToTestCaseException.class
    })
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public String handleInvalidTestObjectUpdate(InvalidTestObjectUpdateException ex) {
        return ex.getMessage();
    }
}
