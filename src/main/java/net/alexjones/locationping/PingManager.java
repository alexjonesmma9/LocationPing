package net.alexjones.locationping;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.text.Text;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public class PingManager {
    public static final PingManager INSTANCE = new PingManager();
    private final List<Ping> pings = new ArrayList<>();
    private final HttpClient client = HttpClient.newHttpClient();
    private final Gson gson = new Gson();
    private final ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor();

    private PingManager() {}

    public void startPolling() {
        scheduler.scheduleAtFixedRate(this::pollServer, 0, 2, TimeUnit.SECONDS);
    }

    public List<Ping> getPings() {
        synchronized (pings) {
            return new ArrayList<>(pings);
        }
    }

    private void pollServer() {
        if (!PingConfig.getReceivePings()) return; // Toggle Recieve Logic
        
        String url = PingConfig.getServerUrl();
        // Require Login
        String token = PingConfig.getSessionToken();
        if (url.isEmpty() || token.isEmpty()) return;

        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(url + "/api/pings"))
                    .header("X-Auth-Token", token)
                    .GET()
                    .build();

            client.sendAsync(request, HttpResponse.BodyHandlers.ofString())
                    .thenAccept(response -> {
                        if (response.statusCode() == 200) {
                            updatePings(response.body());
                        } else if (response.statusCode() == 401 || response.statusCode() == 403) {
                             // Invalid token or blacklisted
                             PingConfig.setSessionToken(""); // Logout
                             sendMessage("§cDisconnected from ping server (Auth failed or Blacklisted).");
                        }
                    });
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void updatePings(String json) {
        try {
            JsonArray array = gson.fromJson(json, JsonArray.class);
            List<Ping> newPings = new ArrayList<>();
            long now = System.currentTimeMillis();

            for (JsonElement el : array) {
                JsonObject obj = el.getAsJsonObject();
                long expiresAt = obj.get("expiresAt").getAsLong();
                String id = obj.get("id").getAsString();
                
                // Client Side Deletion Logic
                if (PingConfig.isPingIgnored(id)) continue;
                
                if (expiresAt > now) {
                    newPings.add(new Ping(
                            id,
                            obj.get("x").getAsDouble(),
                            obj.get("y").getAsDouble(),
                            obj.get("z").getAsDouble(),
                            obj.get("label").getAsString(),
                            obj.get("dimension").getAsString(),
                            expiresAt,
                            obj.has("type") ? obj.get("type").getAsString() : "LOCATION",
                            obj.has("author") ? obj.get("author").getAsString() : "Unknown"
                    ));
                }
            }
            
            synchronized (pings) {
                pings.clear();
                pings.addAll(newPings);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public void login(String username, String password) {
         System.out.println("PING_MOD: Starting login process...");
         // Force default URL if config is invalid/empty to be safe
         String url = PingConfig.getServerUrl();
         if (url == null || url.trim().isEmpty()) {
             url = "https://locationpingserv.onrender.com";
             System.out.println("PING_MOD: Config URL was empty, using default.");
         }
         url = url.trim(); // remove trailing/leading spaces
         if (url.endsWith("/")) url = url.substring(0, url.length() - 1); // Remove trailing slash

         // sendMessage("§eConnecting to " + url + " as " + username + "...");
         System.out.println("PING_MOD: Login URL: " + url + "/api/auth/login");
         
         try {
             JsonObject json = new JsonObject();
             json.addProperty("username", username);
             json.addProperty("password", password);
             String jsonBody = gson.toJson(json);
             System.out.println("PING_MOD: Payload: " + jsonBody);
             
             HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(url + "/api/auth/login"))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(jsonBody))
                    .build();
             
             System.out.println("PING_MOD: Request built, sending async...");

             client.sendAsync(request, HttpResponse.BodyHandlers.ofString())
                .thenAccept(res -> {
                    System.out.println("PING_MOD: Response received. Status: " + res.statusCode());
                    if (res.statusCode() == 200) {
                        try {
                            JsonObject body = gson.fromJson(res.body(), JsonObject.class);
                            PingConfig.setSessionToken(body.get("token").getAsString());
                            PingConfig.setSessionRole(body.get("role").getAsString());
                            sendMessage("§aLogged in successfully as " + PingConfig.getSessionRole());
                            System.out.println("PING_MOD: Token set: " + PingConfig.getSessionToken().substring(0, 5) + "...");
                        } catch (Exception e) {
                            sendMessage("§cLogin response parse error: " + e.getMessage());
                            e.printStackTrace();
                        }
                    } else {
                        sendMessage("§cLogin failed: " + res.statusCode() + " - " + res.body());
                        System.out.println("PING_MOD: Failure body: " + res.body());
                    }
                })
                .exceptionally(e -> {
                    System.out.println("PING_MOD: Async Error: " + e.getMessage());
                    e.printStackTrace();
                    sendMessage("§cConnection Error: " + e.getMessage());
                    if (e.getCause() != null) {
                        sendMessage("§cCause: " + e.getCause().getClass().getSimpleName() + " - " + e.getCause().getMessage());
                    }
                    return null;
                });
         } catch (Exception e) {
             System.out.println("PING_MOD: Setup Error: " + e.getMessage());
             e.printStackTrace();
             sendMessage("§cSetup Error: " + e.getMessage());
         }
    }

    public void adminBlacklist(String targetUser, boolean isAdd) {
         if (!"ADMIN".equals(PingConfig.getSessionRole())) {
             sendMessage("§cYou are not an admin.");
             return;
         }
         String url = PingConfig.getServerUrl();
         JsonObject json = new JsonObject();
         json.addProperty("username", targetUser);
         
         HttpRequest.Builder builder = HttpRequest.newBuilder()
            .uri(URI.create(url + "/api/blacklist"))
            .header("X-Auth-Token", PingConfig.getSessionToken())
            .header("Content-Type", "application/json");

         HttpRequest req = isAdd ? 
            builder.POST(HttpRequest.BodyPublishers.ofString(gson.toJson(json))).build() :
            // For remove we might need a different method or endpoint, assuming GET for show, DELETE for remove? 
            // Simplified instructions said POST /api/blacklist adds. Let's assume DELETE removes.
             builder.method("DELETE", HttpRequest.BodyPublishers.ofString(gson.toJson(json))).build();

         client.sendAsync(req, HttpResponse.BodyHandlers.ofString())
             .thenAccept(res -> sendMessage("§aBlacklist updated: " + res.statusCode()));
    }
    
    public void showBlacklist() {
         if (!"ADMIN".equals(PingConfig.getSessionRole())) return;
         String url = PingConfig.getServerUrl();
         HttpRequest req = HttpRequest.newBuilder()
            .uri(URI.create(url + "/api/blacklist"))
             .header("X-Auth-Token", PingConfig.getSessionToken())
             .GET().build();
         
         client.sendAsync(req, HttpResponse.BodyHandlers.ofString())
             .thenAccept(res -> sendMessage("§eBlacklist: " + res.body()));
    }

    public void sendPing(double x, double y, double z, String label, String dimension, String duration, String type) {
        String url = PingConfig.getServerUrl();
        String token = PingConfig.getSessionToken();
        
        if (token.isEmpty()) {
            sendMessage("§cError: You must log in with /pinglogin first!");
            return;
        }

        JsonObject json = new JsonObject();
        json.addProperty("x", x);
        json.addProperty("y", y);
        json.addProperty("z", z);
        json.addProperty("label", label);
        json.addProperty("dimension", dimension);
        json.addProperty("duration", duration); // Changed from durationIds to duration
        json.addProperty("type", type);

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url + "/api/pings"))
                .header("Content-Type", "application/json")
                .header("X-Auth-Token", token)
                .POST(HttpRequest.BodyPublishers.ofString(gson.toJson(json)))
                .build();

        client.sendAsync(request, HttpResponse.BodyHandlers.ofString())
                .thenAccept(res -> {
                    if (res.statusCode() != 200) {
                        sendMessage("§cFailed to send ping: " + res.statusCode());
                    } else {
                        sendMessage("§aPing sent!");
                    }
                });
    }

    public void deletePing(String id) {
        String url = PingConfig.getServerUrl();
        String token = PingConfig.getSessionToken();

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url + "/api/pings/" + id))
                .header("X-Auth-Token", token)
                .DELETE()
                .build();

        client.sendAsync(request, HttpResponse.BodyHandlers.ofString())
                .thenAccept(res -> {
                    if (res.statusCode() == 200) {
                        sendMessage("§aPing deleted.");
                        pollServer(); // Force refresh
                    } else {
                        sendMessage("§cFailed to delete ping.");
                    }
                });
    }

    private void sendMessage(String text) {
        MinecraftClient mc = MinecraftClient.getInstance();
        mc.execute(() -> {
            if (mc.player != null) {
                mc.player.sendMessage(Text.of(text), false);
            }
        });
    }
}
