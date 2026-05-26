package com.createsend;

import static org.assertj.core.api.Assertions.assertThat;

import com.createsend.api.ClientsApi;
import com.createsend.api.UtilApi;
import com.createsend.api.model.DetailedList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

/**
 * Optional live smoke test against Campaign Monitor.
 *
 * <p>Runs only when CM_API_KEY is set to avoid leaking secrets and to keep CI deterministic.
 */
@EnabledIfEnvironmentVariable(named = "CM_RUN_LIVE_TESTS", matches = "true")
class LiveApiSmokeTest {

    @Test
    void utilClients_withRealApiKey_returnsData() throws Exception {
        String apiKey = requiredApiKey();
        System.out.println("[LiveApiSmokeTest] Calling utilClients(v3.3)...");

        CreateSendClient client = CreateSendClient.withApiKey(apiKey).build();
        UtilApi utilApi = client.api(UtilApi.class);

        Object clients = utilApi.utilClients("json", "v3.3", null);
        System.out.println("[LiveApiSmokeTest] utilClients response: " + clients);
        assertThat(clients).isNotNull();
    }

    @Test
    void utilTimezones_withRealApiKey_returnsData() throws Exception {
        String apiKey = requiredApiKey();
        System.out.println("[LiveApiSmokeTest] Calling utilTimezones(v3.3)...");

        CreateSendClient client = CreateSendClient.withApiKey(apiKey).build();
        UtilApi utilApi = client.api(UtilApi.class);

        var timezones = utilApi.utilTimezones("json", "v3.3");
        System.out.println("[LiveApiSmokeTest] utilTimezones count: " + timezones.size());
        assertThat(timezones).isNotNull();
        assertThat(timezones).isNotEmpty();
    }

    @Test
    void audienceLists_withRealApiKey_returnsData() throws Exception {
        String apiKey = requiredApiKey();
        String configuredClientId = System.getenv("CM_CLIENT_ID");

        CreateSendClient client = CreateSendClient.withApiKey(apiKey).build();
        UtilApi utilApi = client.api(UtilApi.class);
        ClientsApi clientsApi = client.api(ClientsApi.class);

        Object clients = utilApi.utilClients("json", "v3.3", null);
        String clientId =
                Optional.ofNullable(configuredClientId)
                        .filter(id -> !id.isBlank())
                        .orElseGet(() -> inferClientId(clients).orElse(null));

        System.out.println("[LiveApiSmokeTest] Resolved clientId: " + clientId);
        assertThat(clientId)
                .withFailMessage(
                        "Unable to infer client id from utilClients response. Set CM_CLIENT_ID env var.")
                .isNotBlank();

        List<DetailedList> audienceLists = clientsApi.clientsDetailedlists(clientId, "json", "v3.3");

        System.out.println("[LiveApiSmokeTest] audience list count: " + audienceLists.size());
        for (DetailedList list : audienceLists) {
            System.out.println(
                    "[LiveApiSmokeTest] audience => id="
                            + list.getListID()
                            + ", name="
                            + list.getName());
        }

        assertThat(audienceLists).isNotNull();
    }

    private static Optional<String> inferClientId(Object clientsPayload) {
        if (!(clientsPayload instanceof List<?> clients) || clients.isEmpty()) {
            return Optional.empty();
        }
        Object first = clients.getFirst();
        if (!(first instanceof Map<?, ?> firstMap)) {
            return Optional.empty();
        }
        Object id = firstMap.get("ClientID");
        if (id == null) {
            id = firstMap.get("ClientId");
        }
        if (id == null) {
            id = firstMap.get("clientId");
        }
        return Optional.ofNullable(id).map(String::valueOf).filter(v -> !v.isBlank());
    }

    private static String requiredApiKey() {
        String apiKey = System.getenv("CM_API_KEY");
        assertThat(apiKey)
                .withFailMessage("Set CM_API_KEY when CM_RUN_LIVE_TESTS=true")
                .isNotBlank();
        return apiKey;
    }
}




