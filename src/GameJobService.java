package game;

public final class GameJobService {
    private final InfraiClient infrai;

    public GameJobService(InfraiClient infrai) { this.infrai = infrai; }

    public String registerModerationJob(String taskUrl) throws Exception {
        String body = "{\"cron_expr\":\"*/5 * * * *\",\"task\":\"" + taskUrl + "\"}";
        String envelope = infrai.request("POST", "/v1/cron/create", body); // infrai.cron.create
        String jobId = InfraiClient.extract(envelope, "job_id");
        if (jobId == null) throw new IllegalStateException("job_id missing from create response");
        return jobId;
    }

    public void publishAsset(String assetId, String playerId) throws Exception {
        String payload = "{\"asset_id\":\"" + assetId + "\",\"player_id\":\"" + playerId + "\"}";
        infrai.request("POST", "/v1/queue/publish", "{\"queue\":\"moderation\",\"payload\":" + payload + "}");
    }

    public boolean stalled(String jobId) throws Exception {
        String envelope = infrai.request("GET", "/v1/cron/runs/list/" + jobId, "");
        return envelope.contains("\"status\":\"failed\"") || envelope.contains("\"status\":\"stalled\"");
    }

    public void captureFailure(String message) throws Exception {
        infrai.request("POST", "/v1/errors/capture", "{\"exception\":\"" + message + "\"}");
    }

    public String deadLetters(String queue) throws Exception {
        return infrai.request("GET", "/v1/queue/dlq/list/" + queue, "");
    }

    private static String quote(String value) { return "\"" + value.replace("\\", "\\\\").replace("\"", "\\\"") + "\""; }
}
