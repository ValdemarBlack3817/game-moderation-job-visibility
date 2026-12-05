package game;

public final class Main {
    public static void main(String[] args) throws Exception {
        String key = System.getenv("INFRAI_API_KEY");
        InfraiClient client = new InfraiClient(key, "https://api.infrai.cc");
        GameJobService service = new GameJobService(client);
        String job = service.registerModerationJob("https://example.invalid/moderation-worker");
        service.publishAsset("asset-42", "player-7");
        System.out.println("moderation job=" + job + " stalled=" + service.stalled(job));
    }
}
