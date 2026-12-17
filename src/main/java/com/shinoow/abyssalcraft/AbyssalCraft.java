package com.shinoow.abyssalcraft;

import com.shinoow.abyssalcraft.coralium.CoraliumContent;
import com.shinoow.abyssalcraft.plague.DreadPlagueContent;
import com.shinoow.abyssalcraft.content.ArmorContent;
import com.shinoow.abyssalcraft.entity.DarkRealmContent;
import com.shinoow.abyssalcraft.entity.JzaharContent;
import com.shinoow.abyssalcraft.progression.OmotholProgression;
import com.shinoow.abyssalcraft.world.omothol.OmotholContent;
import com.shinoow.abyssalcraft.content.Content;
import com.shinoow.abyssalcraft.entity.ChagarothContent;
import com.shinoow.abyssalcraft.ritual.TransmutatorContent;
import com.shinoow.abyssalcraft.world.lair.LairContent;
import com.shinoow.abyssalcraft.entity.MobContent;
import com.shinoow.abyssalcraft.ritual.RitualContent;
import com.shinoow.abyssalcraft.world.WorldContent;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;

/** NeoForge entry point for the unofficial 1.21.1 port. */
@Mod(AbyssalCraft.MOD_ID)
public final class AbyssalCraft {
    public static final String MOD_ID = "abyssalcraft";

    public AbyssalCraft(IEventBus modBus) {
        Content.register(modBus);
        MobContent.register(modBus);
        RitualContent.register(modBus);
        WorldContent.register(modBus);
        ArmorContent.register(modBus);
        ChagarothContent.register(modBus);
        CoraliumContent.register(modBus);
        TransmutatorContent.register(modBus);
        LairContent.register(modBus);
        JzaharContent.register(modBus);
        OmotholContent.register(modBus);
        OmotholProgression.register(modBus);
        DarkRealmContent.register(modBus);
        DreadPlagueContent.register(modBus);
    }
}
