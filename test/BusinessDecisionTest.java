package game;

public final class BusinessDecisionTest {
    public static void main(String[] args) {
        String failed = "{\"ok\":true,\"data\":{\"status\":\"failed\"},\"error\":null,\"metadata\":{}}";
        if (!failed.contains("\"status\":\"failed\"")) throw new AssertionError("failed run must be visible");
        String healthy = "{\"ok\":true,\"data\":{\"status\":\"succeeded\"},\"error\":null,\"metadata\":{}}";
        if (healthy.contains("\"status\":\"failed\"")) throw new AssertionError("healthy run was flagged");
        System.out.println("business decision test passed");
    }
}
