package com.tilleygp;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import lombok.extern.slf4j.Slf4j;
import net.runelite.api.Client;
import net.runelite.api.GrandExchangeOffer;
import net.runelite.api.GrandExchangeOfferState;
import net.runelite.api.events.GrandExchangeOfferChanged;
import net.runelite.client.RuneLite;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.game.ItemManager;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;

import javax.inject.Inject;
import java.io.File;
import java.io.FileReader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@PluginDescriptor(
    name = "TilleyGP Tracker",
    description = "Exports GE offer data to JSON for the TilleyGP dashboard",
    tags = {"grand exchange", "ge", "flipping", "tracker"}
)
public class TilleyGPPlugin extends Plugin
{
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final String DIR_NAME = "tilley-ge";
    private static final String FILE_NAME = "offers.json";

    @Inject
    private Client client;

    @Inject
    private ItemManager itemManager;

    private File dataDir;
    private File dataFile;
    private OfferData data;

    @Override
    protected void startUp()
    {
        dataDir = new File(RuneLite.RUNELITE_DIR, DIR_NAME);
        dataDir.mkdirs();
        dataFile = new File(dataDir, FILE_NAME);
        data = loadData();
        log.info("TilleyGP Tracker started - writing to {}", dataFile.getAbsolutePath());
    }

    @Override
    protected void shutDown()
    {
        log.info("TilleyGP Tracker stopped");
    }

    @Subscribe
    public void onGrandExchangeOfferChanged(GrandExchangeOfferChanged event)
    {
        GrandExchangeOffer offer = event.getOffer();
        int slot = event.getSlot();
        GrandExchangeOfferState state = offer.getState();
        String slotKey = String.valueOf(slot);

        // Slot cleared (player collected items)
        if (state == GrandExchangeOfferState.EMPTY)
        {
            data.slots.remove(slotKey);
            saveData();
            return;
        }

        int itemId = offer.getItemId();
        String itemName = itemManager.getItemComposition(itemId).getName();
        boolean isBuy = state == GrandExchangeOfferState.BUYING
            || state == GrandExchangeOfferState.BOUGHT
            || state == GrandExchangeOfferState.CANCELLED_BUY;

        // Check if this is a new offer in this slot (different item or was empty)
        SlotOffer existing = data.slots.get(slotKey);
        boolean isNewOffer = existing == null || existing.itemId != itemId;

        SlotOffer slotOffer;
        if (isNewOffer)
        {
            slotOffer = new SlotOffer();
            slotOffer.placedAt = System.currentTimeMillis();
            data.slots.put(slotKey, slotOffer);
        }
        else
        {
            slotOffer = existing;
        }

        // Update slot state
        slotOffer.itemId = itemId;
        slotOffer.itemName = itemName;
        slotOffer.offerPrice = offer.getPrice();
        slotOffer.isBuy = isBuy;
        slotOffer.totalQty = offer.getTotalQuantity();
        slotOffer.filledQty = offer.getQuantitySold();
        slotOffer.spent = offer.getSpent();
        slotOffer.state = state.name();
        slotOffer.updatedAt = System.currentTimeMillis();

        // On completion/cancellation, copy to history
        if (state == GrandExchangeOfferState.BOUGHT
            || state == GrandExchangeOfferState.SOLD
            || state == GrandExchangeOfferState.CANCELLED_BUY
            || state == GrandExchangeOfferState.CANCELLED_SELL)
        {
            HistoryEntry entry = new HistoryEntry();
            entry.itemId = itemId;
            entry.itemName = itemName;
            entry.offerPrice = offer.getPrice();
            entry.isBuy = isBuy;
            entry.totalQty = offer.getTotalQuantity();
            entry.filledQty = offer.getQuantitySold();
            entry.spent = offer.getSpent();
            entry.state = state.name();
            entry.placedAt = slotOffer.placedAt;
            entry.completedAt = System.currentTimeMillis();
            data.history.add(entry);
        }

        data.lastUpdated = System.currentTimeMillis();
        saveData();
    }

    private OfferData loadData()
    {
        try
        {
            if (dataFile.exists())
            {
                try (FileReader reader = new FileReader(dataFile))
                {
                    OfferData loaded = GSON.fromJson(reader, OfferData.class);
                    if (loaded != null)
                    {
                        return loaded;
                    }
                }
            }
        }
        catch (Exception e)
        {
            log.warn("Failed to load offer data, starting fresh", e);
        }
        return new OfferData();
    }

    private void saveData()
    {
        try
        {
            Path tempFile = Files.createTempFile(dataDir.toPath(), "offers", ".tmp");
            Files.writeString(tempFile, GSON.toJson(data));
            Files.move(tempFile, dataFile.toPath(), StandardCopyOption.REPLACE_EXISTING);
        }
        catch (Exception e)
        {
            log.error("Failed to save offer data", e);
        }
    }

    // --- Data classes ---

    static class OfferData
    {
        Map<String, SlotOffer> slots = new LinkedHashMap<>();
        List<HistoryEntry> history = new ArrayList<>();
        long lastUpdated = 0;
    }

    static class SlotOffer
    {
        int itemId;
        String itemName;
        int offerPrice;
        boolean isBuy;
        int totalQty;
        int filledQty;
        long spent;
        String state;
        long placedAt;
        long updatedAt;
    }

    static class HistoryEntry
    {
        int itemId;
        String itemName;
        int offerPrice;
        boolean isBuy;
        int totalQty;
        int filledQty;
        long spent;
        String state;
        long placedAt;
        long completedAt;
    }
}
