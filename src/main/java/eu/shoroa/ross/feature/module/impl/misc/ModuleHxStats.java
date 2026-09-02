package eu.shoroa.ross.feature.module.impl.misc;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import eu.shoroa.nori.Nori;
import eu.shoroa.nori.NoriSerializer;
import eu.shoroa.nori.parse.Node;
import eu.shoroa.ross.event.EventChatReceived;
import eu.shoroa.ross.event.EventSelfUpdate;
import eu.shoroa.ross.event.Hud;
import eu.shoroa.ross.event.api.Subscribe;
import eu.shoroa.ross.feature.module.Category;
import eu.shoroa.ross.feature.module.Module;
import eu.shoroa.ross.render.ui.Align;
import eu.shoroa.ross.render.ui.Fonts;
import eu.shoroa.ross.render.ui.UI;
import eu.shoroa.ross.utils.io.Res;
import eu.shoroa.ross.utils.player.ChatUtil;
import io.github.humbleui.skija.Paint;
import net.minecraft.client.network.NetworkPlayerInfo;
import net.minecraft.entity.Entity;
import net.minecraft.entity.boss.EntityWither;
import net.minecraft.util.IChatComponent;
import net.minecraft.world.World;
import org.jetbrains.annotations.ApiStatus;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileWriter;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import static eu.shoroa.ross.Client.mc;

public class ModuleHxStats extends Module {
    private final File apiFile;
    private final Nori nori = new Nori();
    private final Gson gson = new GsonBuilder().create();
    private final ExecutorService apiExecutor = Executors.newFixedThreadPool(2);

    private String apiKey;
    private World lastWorld;
    private boolean isInBedwars;
    private boolean gameInProgress;
    private HypixelGame currentGame;

    private static final long PLAYER_SAMPLE_INTERVAL = 500L;
    private static final long PLAYER_REFRESH_INTERVAL = 60_000L;
    private static final int REQUIRED_SAMPLES = 3;

    private long nextPlayerSample;
    private int playerSampleCount;
    private final List<Set<String>> playerSamples = new ArrayList<>();
    private final Map<String, PlayerStats> players = new HashMap<>();

    public ModuleHxStats() {
        super("Hypixel Stats", "Displays stats about players on hypixel.", Category.MISC, "\ue699");
        apiFile = new File(mc.mcDataDir, "ross/hypixel.nori");
    }

    @Override
    public void onEnable() {
        super.onEnable();

        try {
            if (!apiFile.exists()) {
                apiFile.createNewFile();
                Node<?> root = nori.newObject("hypixel");
                nori.insertProperty(root, "api_key", nori.newString("KEY"));

                try (BufferedWriter writer = new BufferedWriter(new FileWriter(apiFile))) {
                    writer.write(NoriSerializer.stringify(root));
                }

                ChatUtil.error("Please set your Hypixel API key in hypixel.nori file!");
                toggle();
                return;
            }

            Node<?> root = nori.parse(Res.readFile(apiFile.getAbsolutePath()));

            if (root.get("api_key") == null) {
                ChatUtil.error("Invalid hypixel.nori file! Please delete it and toggle the module, then set the `api_key`.");
                toggle();
                return;
            }

            apiKey = root.get("api_key").getString().toString();

            if (apiKey.equals("KEY") || apiKey.trim().isEmpty()) {
                ChatUtil.error("Please set your Hypixel API key in hypixel.nori file!");
                toggle();
            }
        } catch (Exception e) {
            ChatUtil.error("Failed to load Hypixel API key.");
            toggle();
        }
    }

    @Subscribe
    @ApiStatus.Internal
    public void onEventChat(EventChatReceived e) {
        String msg = e.message.getUnformattedText().trim();

        if (!isLocraw(msg)) return;

        e.setCanceled(true);

        try {
            currentGame = gson.fromJson(msg, HypixelGame.class);

            if (currentGame == null) return;

            isInBedwars = "BEDWARS".equalsIgnoreCase(currentGame.gametype) && currentGame.mode != null && !currentGame.mode.isEmpty() && currentGame.map != null && !currentGame.map.isEmpty() && currentGame.mode.toLowerCase().startsWith("bedwars");

            ChatUtil.info("Locraw: " + currentGame.gametype + " / " + currentGame.mode + " / " + currentGame.map);
        } catch (Exception ex) {
            ChatUtil.error("Failed to parse locraw.");
        }
    }

    private boolean isLocraw(String msg) {
        return msg.startsWith("{\"server\":");
    }

    @Subscribe
    @ApiStatus.Internal
    public void onUpdate(EventSelfUpdate e) {
        if (lastWorld != mc.theWorld) {
            onWorldChange();
            return;
        }

        if (!isInBedwars || mc.theWorld == null) return;

        if (!gameInProgress) {
            updateGameState();
            return;
        }

        updatePlayerDetection();
        refreshPlayerStats();
    }

    private void updateGameState() {
        for (Entity entity : mc.theWorld.loadedEntityList) {
            if (!(entity instanceof EntityWither)) continue;

            EntityWither wither = (EntityWither) entity;
            String name = wither.getDisplayName().getUnformattedText().toLowerCase();

            gameInProgress = !name.contains("playing");

            if (gameInProgress) resetPlayerDetection();

            return;
        }
    }

    private void updatePlayerDetection() {
        if (playerSampleCount >= REQUIRED_SAMPLES) return;

        long now = System.currentTimeMillis();

        if (now < nextPlayerSample) return;

        playerSamples.add(getCurrentTabPlayers());
        playerSampleCount++;
        nextPlayerSample = now + PLAYER_SAMPLE_INTERVAL;

        if (playerSampleCount >= REQUIRED_SAMPLES) confirmPlayers();
    }

    private Set<String> getCurrentTabPlayers() {
        Set<String> result = new HashSet<>();

        if (mc.getNetHandler() == null) return result;

        for (NetworkPlayerInfo info : mc.getNetHandler().getPlayerInfoMap()) {
            if (info == null || info.getGameProfile() == null) continue;

            String name = info.getGameProfile().getName();

            if (name != null && !name.isEmpty()) result.add(name);
        }

        return result;
    }

    private void confirmPlayers() {
        if (playerSamples.size() < REQUIRED_SAMPLES) return;

        Set<String> confirmed = new HashSet<>(playerSamples.get(0));

        for (int i = 1; i < playerSamples.size(); i++)
            confirmed.retainAll(playerSamples.get(i));

        for (String name : confirmed) {
            if (players.containsKey(name)) continue;

            PlayerStats stats = new PlayerStats(name);
            players.put(name, stats);

            NetworkPlayerInfo info = getPlayerInfo(name);
            if (info != null && info.getGameProfile() != null) fetchStats(stats, info.getGameProfile().getId());
        }

        playerSamples.clear();
    }

    private NetworkPlayerInfo getPlayerInfo(String name) {
        if (mc.getNetHandler() == null) return null;

        for (NetworkPlayerInfo info : mc.getNetHandler().getPlayerInfoMap()) {
            if (info == null || info.getGameProfile() == null) continue;

            if (name.equalsIgnoreCase(info.getGameProfile().getName())) return info;
        }

        return null;
    }

    private void refreshPlayerStats() {
        long now = System.currentTimeMillis();

        for (PlayerStats player : players.values()) {
            if (player.loading || now - player.lastFetch < PLAYER_REFRESH_INTERVAL) continue;

            NetworkPlayerInfo info = getPlayerInfo(player.name);

            if (info == null || info.getGameProfile() == null) continue;

            fetchStats(player, info.getGameProfile().getId());
        }
    }

    private void fetchStats(PlayerStats player, UUID uuid) {
        if (apiKey == null || apiKey.trim().isEmpty() || apiKey.equals("KEY")) return;

        if (player.loading) return;

        player.loading = true;
        player.lastFetch = System.currentTimeMillis();

        apiExecutor.execute(() -> {
            HttpURLConnection connection = null;

            try {
                String urlString = "https://api.hypixel.net/v2/player?key=" + apiKey + "&uuid=" + uuid.toString();

                URL url = new URL(urlString);
                connection = (HttpURLConnection) url.openConnection();
                connection.setRequestMethod("GET");
                connection.setConnectTimeout(5000);
                connection.setReadTimeout(5000);

                int status = connection.getResponseCode();

                if (status != 200) {
                    System.err.println("Hypixel API returned HTTP " + status);
                    return;
                }

                try (BufferedReader reader = new BufferedReader(new InputStreamReader(connection.getInputStream()))) {

                    HypixelResponse response = gson.fromJson(reader, HypixelResponse.class);

                    if (response == null || !response.success) {
                        System.err.println("Hypixel API request failed for " + player.name);
                        return;
                    }

                    if (response.player == null) {
                        System.out.println("No Hypixel player data for " + player.name);
                        return;
                    }

                    PlayerData data = response.player;
                    BedwarsStats bw = data.stats != null ? data.stats.Bedwars : null;

                    if (bw == null) {
                        System.out.println("No BedWars stats for " + player.name);
                        return;
                    }

                    player.star = bw.Experience / 5000;
                    player.wins = bw.Wins;
                    player.finalKills = bw.FinalKills;
                    player.finalDeaths = bw.FinalDeaths;
                    player.fkdr = bw.FinalDeaths == 0 ? bw.FinalKills : (double) bw.FinalKills / bw.FinalDeaths;

                    System.out.println(player.name + " | " + player.star + "★ | " + player.fkdr + " FKDR | " + player.wins + " wins");
                }
            } catch (Exception ex) {
                System.err.println("Failed to fetch stats for " + player.name + ": " + ex.getMessage());
            } finally {
                player.loading = false;

                if (connection != null) connection.disconnect();
            }
        });
    }

    private void resetPlayerDetection() {
        playerSamples.clear();
        playerSampleCount = 0;
        nextPlayerSample = System.currentTimeMillis();
        players.clear();
    }

    private void onWorldChange() {
        lastWorld = mc.theWorld;
        isInBedwars = false;
        gameInProgress = false;
        currentGame = null;
        resetPlayerDetection();

        if (mc.thePlayer != null) mc.thePlayer.sendChatMessage("/locraw");
    }

    @Subscribe
    @ApiStatus.Internal
    public void onHUD(Hud.Layer e) {
        if (!e.is(Hud.Layer.NAME_SKIA_TOP)) return;

        try (Paint p = new Paint()) {
            p.setColor(-1);

            UI.drawText("Game: " + (currentGame != null ? currentGame.gametype + " / " + currentGame.mode + " / " + currentGame.map : "N/A"), 2, 2, Fonts.GoogleFlex, 16f, Align.TOP_LEFT, p);
            UI.drawText("Is In Bedwars: " + isInBedwars, 2, 18, Fonts.GoogleFlex, 16f, Align.TOP_LEFT, p);
            UI.drawText("Game In Progress: " + gameInProgress, 2, 34, Fonts.GoogleFlex, 16f, Align.TOP_LEFT, p);
            UI.drawText("Detected Players: " + players.size(), 2, 50, Fonts.GoogleFlex, 16f, Align.TOP_LEFT, p);
        }
    }

    @Override
    public void onDisable() {
        super.onDisable();
        apiExecutor.shutdownNow();
        players.clear();
        playerSamples.clear();
    }

    private static class HypixelGame {
        final String server;
        final String gametype;
        final String mode;
        final String map;

        private HypixelGame(String server, String gametype, String mode, String map) {
            this.server = server;
            this.gametype = gametype;
            this.mode = mode;
            this.map = map;
        }
    }

    private static class PlayerStats {
        final String name;

        volatile boolean loading;
        volatile long lastFetch;

        int star;
        int wins;
        int finalKills;
        int finalDeaths;
        double fkdr;

        PlayerStats(String name) {
            this.name = name;
        }
    }

    private static class HypixelResponse {
        boolean success;
        PlayerData player;
    }

    private static class PlayerData {
        Stats stats;
    }

    private static class Stats {
        BedwarsStats Bedwars;
    }

    private static class BedwarsStats {
        int Experience;
        int Wins;
        int FinalKills;
        int FinalDeaths;
    }
}