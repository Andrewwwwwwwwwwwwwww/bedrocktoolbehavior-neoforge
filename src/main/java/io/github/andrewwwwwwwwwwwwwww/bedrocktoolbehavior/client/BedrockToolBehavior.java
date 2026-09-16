package io.github.andrewwwwwwwwwwwwwww.bedrocktoolbehavior.client;

import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.common.NeoForge;
import com.mojang.blaze3d.platform.InputConstants;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * NeoForge entrypoint. Registers the toggle key (Options - Controls - "BedrockToolBehavior") and
 * drives {@link UseRateTracker}'s tick clock. Default key is {@code '}, which the vanilla
 * keybinds and the other mods here leave free.
 *
 * <p>Everything the mod actually does lives in {@link UseRateTracker} and the Minecraft mixin,
 * both of which are identical to the Fabric edition. This class is the only file that differs.
 */
@Mod(value = BedrockToolBehavior.MOD_ID, dist = Dist.CLIENT)
public class BedrockToolBehavior {

    public static final String MOD_ID = "bedrocktoolbehavior";
    public static final Logger LOGGER = LoggerFactory.getLogger("BedrockToolBehavior");

    private static KeyMapping toggle;

    public BedrockToolBehavior(IEventBus modBus) {
        ToolBehaviorConfig.load(FMLPaths.CONFIGDIR.get());

        // Key registration is a mod-bus event; the client tick is a game-bus one.
        modBus.addListener(BedrockToolBehavior::registerKeyMappings);
        NeoForge.EVENT_BUS.addListener(BedrockToolBehavior::onClientTick);

        ToolBehaviorConfig cfg = ToolBehaviorConfig.get();
        LOGGER.info("BedrockToolBehavior ready - enabled={}, hoe={}, shovel={}, axe={}, pollDelay={}, sameBlockCooldown={}",
                cfg.enabled, cfg.hoe, cfg.shovel, cfg.axe, cfg.pollDelay, cfg.sameBlockCooldown);
    }

    /**
     * Builds the category directly rather than through vanilla's {@code Category.register}: that
     * static throws when an id is already present, and NeoForge keeps its own modded-category map
     * which it later sorts into vanilla's order itself. Registering in both places double-registers.
     */
    private static void registerKeyMappings(RegisterKeyMappingsEvent event) {
        KeyMapping.Category category =
                new KeyMapping.Category(Identifier.fromNamespaceAndPath(MOD_ID, "keys"));
        event.registerCategory(category);

        toggle = new KeyMapping("key.bedrocktoolbehavior.toggle", InputConstants.KEY_APOSTROPHE, category);
        event.register(toggle);
    }

    private static void onClientTick(ClientTickEvent.Post event) {
        Minecraft client = Minecraft.getInstance();
        ToolBehaviorConfig cfg = ToolBehaviorConfig.get();

        if (toggle != null) {
            while (toggle.consumeClick()) {
                cfg.enabled = !cfg.enabled;
                cfg.save();
                announce(client, cfg.enabled);
            }
        }
        UseRateTracker.onClientTick(client);
    }

    /** Action-bar toggle feedback: "BedrockToolBehavior: ON". */
    private static void announce(Minecraft client, boolean enabled) {
        if (client.player == null) return;
        client.player.sendOverlayMessage(
                Component.translatable("bedrocktoolbehavior.msg.toggle").withStyle(ChatFormatting.AQUA)
                        .append(Component.literal(": ").withStyle(ChatFormatting.GRAY))
                        .append(Component.translatable(enabled
                                        ? "bedrocktoolbehavior.msg.on"
                                        : "bedrocktoolbehavior.msg.off")
                                .withStyle(enabled ? ChatFormatting.GREEN : ChatFormatting.RED)));
    }
}
