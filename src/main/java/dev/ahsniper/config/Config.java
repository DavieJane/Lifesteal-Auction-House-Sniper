package dev.ahsniper.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;

public class Config {
    private static final Logger LOG = LoggerFactory.getLogger("ahsniper");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("ahsniper.json");
    private static Config instance;

    public int scanIntervalTicks = 4;
    public boolean sound = true;
    public boolean chat = true;
    public boolean autoBuy = false;
    public boolean onlyNewListings = false;
    public boolean autoRefresh = false;
    public int refreshTicks = 60;
    public int clickDelayTicks = 6;
    public int maxPurchasesPerSession = 5;
    public double fuzzyThreshold = 0.85;

    // Server-specific text, all editable to suit your server
    public String auctionTitleRegex = "(?i)auction|\\bAH\\b";
    public String confirmTitleRegex = "(?i)confirm";
    public String confirmButtonRegex = "(?i)\\b(confirm|yes)\\b";
    public String refreshButtonRegex = "(?i)\\b(refresh|reload)\\b";
    public String priceLabels = "price|cost|buy it now|buy now";
    public String successRegex = "(?i)^\\s*(\\[[^\\]]*\\]\\s*)?you (have )?(successfully )?(purchased|bought)\\b";
    public String failureRegex = "(?i)^\\s*(\\[[^\\]]*\\]\\s*)?.{0,20}(not enough|insufficient|can't afford|cannot afford|no longer available|already (been )?(sold|bought))";

    public List<Target> targets = new ArrayList<>();

    public static Config get() {
        if (instance == null) load();
        return instance;
    }

    private static void load() {
        instance = new Config();
        if (!Files.exists(FILE)) return;
        try {
            Config read = GSON.fromJson(Files.readString(FILE, StandardCharsets.UTF_8), Config.class);
            if (read != null) instance = read;
            if (instance.targets == null) instance.targets = new ArrayList<>();
        } catch (Exception e) {
            LOG.error("Could not read {}; keeping a .broken copy", FILE, e);
            try {
                Files.copy(FILE, FILE.resolveSibling("ahsniper.json.broken"), StandardCopyOption.REPLACE_EXISTING);
            } catch (IOException ignored) {
            }
        }
    }

    public static void save() {
        try {
            Path tmp = FILE.resolveSibling("ahsniper.json.tmp");
            Files.writeString(tmp, GSON.toJson(get()), StandardCharsets.UTF_8);
            Files.move(tmp, FILE, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            LOG.error("Could not save config", e);
        }
    }
}
