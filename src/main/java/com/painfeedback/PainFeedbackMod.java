package com.painfeedback;

import com.mojang.logging.LogUtils;
import com.painfeedback.common.PlayerPain;
import com.painfeedback.config.PainConfig;
import com.painfeedback.network.PainNetwork;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraftforge.common.capabilities.RegisterCapabilitiesEvent;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.slf4j.Logger;

@Mod(PainFeedbackMod.MODID)
public class PainFeedbackMod {
    public static final String MODID = "painfeedback";
    public static final Logger LOGGER = LogUtils.getLogger();

    public PainFeedbackMod() {
        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
        ModRegistry.register(bus);
        bus.addListener(this::commonSetup);
        bus.addListener(this::registerCapabilities);
        bus.addListener(this::buildTabs);
        ModLoadingContext.get().registerConfig(ModConfig.Type.SERVER, PainConfig.SERVER_SPEC);
        ModLoadingContext.get().registerConfig(ModConfig.Type.CLIENT, PainConfig.CLIENT_SPEC);
    }

    private void commonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(PainNetwork::register);
    }

    private void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.register(PlayerPain.class);
    }

    private void buildTabs(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) {
            event.accept(ModRegistry.ALTAR_ITEM);
        }
    }
}
