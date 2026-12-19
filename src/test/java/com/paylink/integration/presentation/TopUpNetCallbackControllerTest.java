package com.paylink.integration.presentation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import com.paylink.payment.application.payment.ReceiveTopUpNetCallback;
import com.paylink.payment.application.payment.TopUpNetCallbackResult;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

class TopUpNetCallbackControllerTest {

  private static final String SECRET = "a-long-topupnet-test-secret-with-32-bytes";

  @Test
  void delegatesValidCallbackToUseCase() {
    ReceiveTopUpNetCallback useCase = mock(ReceiveTopUpNetCallback.class);
    TopUpNetCallbackController controller = new TopUpNetCallbackController(useCase, SECRET);

    ResponseEntity<?> response = controller.handleCallback(
        new TopUpNetCallbackRequest("evt-1", "PAY-1", "success"), SECRET);

    assertEquals(HttpStatus.OK, response.getStatusCode());
    verify(useCase).execute("evt-1", "PAY-1", TopUpNetCallbackResult.SUCCESS);
  }

  @Test
  void returnsBadRequestOnInvalidStatus() {
    ReceiveTopUpNetCallback useCase = mock(ReceiveTopUpNetCallback.class);
    TopUpNetCallbackController controller = new TopUpNetCallbackController(useCase, SECRET);

    ResponseEntity<?> response = controller.handleCallback(
        new TopUpNetCallbackRequest("evt-2", "PAY-2", "PENDING"), SECRET);

    assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
    verifyNoInteractions(useCase);
  }

  @Test
  void returnsConflictWhenUseCaseReportsStateConflict() {
    ReceiveTopUpNetCallback useCase = mock(ReceiveTopUpNetCallback.class);
    doThrow(new IllegalStateException("Conflicting callback result"))
        .when(useCase).execute("evt-3", "PAY-3", TopUpNetCallbackResult.FAILED);
    TopUpNetCallbackController controller = new TopUpNetCallbackController(useCase, SECRET);

    ResponseEntity<?> response = controller.handleCallback(
        new TopUpNetCallbackRequest("evt-3", "PAY-3", "FAILED"), SECRET);

    assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
  }

  @Test
  void rejectsCallbackWithoutMatchingSecret() {
    ReceiveTopUpNetCallback useCase = mock(ReceiveTopUpNetCallback.class);
    TopUpNetCallbackController controller = new TopUpNetCallbackController(useCase, SECRET);

    ResponseEntity<?> response = controller.handleCallback(
        new TopUpNetCallbackRequest("evt-4", "PAY-4", "SUCCESS"), "wrong-secret");

    assertEquals(HttpStatus.UNAUTHORIZED, response.getStatusCode());
    verifyNoInteractions(useCase);
  }
}