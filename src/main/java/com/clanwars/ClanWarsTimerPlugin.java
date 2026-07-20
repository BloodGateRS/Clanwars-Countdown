package com.clanwars;

import com.google.inject.Provides;
import java.util.Locale;
import javax.inject.Inject;
import lombok.Getter;
import net.runelite.api.Client;
import net.runelite.api.SoundEffectID;
import net.runelite.api.events.ChatMessage;
import net.runelite.api.events.GameTick;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.ui.overlay.OverlayManager;
import net.runelite.client.util.Text;

@PluginDescriptor(
        name = "ClanWars Countdown",
        description = "Shows a countdown until Clan Wars walls drop",
        tags = {"clan", "wars", "timer", "pvp"}
)
public class ClanWarsTimerPlugin extends Plugin
{
    private static final double TICK_LENGTH_SECONDS = 0.6d;

    @Inject
    private Client client;

    @Inject
    private OverlayManager overlayManager;

    @Inject
    private ClanWarsTimerOverlay overlay;

    @Inject
    private ClanWarsTimerConfig config;

    @Getter
    private int ticksRemaining = 0;

    @Getter
    private boolean active = false;

    private boolean alertPlayed = false;

    @Provides
    ClanWarsTimerConfig provideConfig(ConfigManager configManager)
    {
        return configManager.getConfig(ClanWarsTimerConfig.class);
    }

    @Override
    protected void startUp()
    {
        reset();
        overlayManager.add(overlay);
    }

    @Override
    protected void shutDown()
    {
        overlayManager.remove(overlay);
        reset();
    }

    private void reset()
    {
        active = false;
        ticksRemaining = 0;
        alertPlayed = false;
    }

    @Subscribe
    public void onChatMessage(ChatMessage event)
    {
        if (isBattleStartMessage(event.getMessage()))
        {
            startTimer();
        }
    }

    @Subscribe
    public void onGameTick(GameTick tick)
    {
        if (!active)
        {
            return;
        }

        ticksRemaining--;

        int secondsRemaining = getSecondsRemaining();

        if (config.soundEnabled()
                && !alertPlayed
                && secondsRemaining == config.alertSeconds())
        {
            client.playSoundEffect(SoundEffectID.UI_BOOP);
            alertPlayed = true;
        }

        if (ticksRemaining <= 0)
        {
            active = false;
            ticksRemaining = 0;
            alertPlayed = false;
        }
    }

    int getSecondsRemaining()
    {
        return (int) Math.ceil(ticksRemaining * TICK_LENGTH_SECONDS);
    }

    String getFormattedTimeRemaining()
    {
        int secondsRemaining = getSecondsRemaining();
        return String.format("%d:%02d", secondsRemaining / 60, secondsRemaining % 60);
    }

    private boolean isBattleStartMessage(String message)
    {
        if (message == null)
        {
            return false;
        }

        String normalized = Text.removeTags(message)
                .replace('\u00A0', ' ')
                .toLowerCase(Locale.ENGLISH)
                .trim();

        boolean nonChallengerMessage = normalized.contains("has initiated a battle");

        boolean challengerMessage = normalized.contains("is being invited to join");

        return nonChallengerMessage || challengerMessage;
    }

    private void startTimer()
    {
        ticksRemaining = (int) Math.ceil(config.wallTime() / TICK_LENGTH_SECONDS);
        active = true;
        alertPlayed = false;
    }
}
