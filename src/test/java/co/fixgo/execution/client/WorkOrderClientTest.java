package co.fixgo.execution.client;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

class WorkOrderClientTest {

    @Test
    void notifyReportRegisteredSkipsCallWhenDisabled() {
        RestClient restClient = mock(RestClient.class);
        WorkOrderClient client = new WorkOrderClient(false, restClient);

        boolean notified = client.notifyReportRegistered(100L, 1L, 1, false);

        assertFalse(notified);
        verifyNoInteractions(restClient);
    }

    @Test
    void notifyReportRegisteredReturnsFalseWhenRemoteCallFails() {
        RestClient restClient = mock(RestClient.class);
        when(restClient.post()).thenThrow(new RestClientException("Connection refused"));
        WorkOrderClient client = new WorkOrderClient(true, restClient);

        boolean notified = client.notifyReportRegistered(100L, 1L, 1, false);

        assertFalse(notified);
    }

    @Test
    void notifyReportRegisteredReturnsTrueWhenRemoteCallSucceeds() {
        RestClient restClient = mock(RestClient.class);
        RestClient.RequestBodyUriSpec bodyUriSpec = mock(RestClient.RequestBodyUriSpec.class);
        RestClient.ResponseSpec responseSpec = mock(RestClient.ResponseSpec.class);

        when(restClient.post()).thenReturn(bodyUriSpec);
        when(bodyUriSpec.uri(any(String.class), any(Object[].class))).thenReturn(bodyUriSpec);
        when(bodyUriSpec.contentType(any())).thenReturn(bodyUriSpec);
        when(bodyUriSpec.body(any(Object.class))).thenReturn(bodyUriSpec);
        when(bodyUriSpec.retrieve()).thenReturn(responseSpec);
        when(responseSpec.toBodilessEntity()).thenReturn(null);

        WorkOrderClient client = new WorkOrderClient(true, restClient);

        boolean notified = client.notifyReportRegistered(100L, 1L, 2, true);

        assertTrue(notified);
    }
}
