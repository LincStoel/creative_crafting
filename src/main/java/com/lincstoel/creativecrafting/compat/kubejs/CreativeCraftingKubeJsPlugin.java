package com.lincstoel.creativecrafting.compat.kubejs;

import com.lincstoel.creativecrafting.event.TransformationEvent;
import dev.latvian.mods.kubejs.event.EventGroupRegistry;
import dev.latvian.mods.kubejs.plugin.KubeJSPlugin;
import net.neoforged.neoforge.common.NeoForge;

/** Named in kubejs.plugins.txt, and only loaded by KubeJS, which is optional. */
public final class CreativeCraftingKubeJsPlugin implements KubeJSPlugin {
    @Override
    public void init() {
        NeoForge.EVENT_BUS.addListener(CreativeCraftingKubeJsPlugin::onTransformation);
    }

    @Override
    public void registerEvents(EventGroupRegistry registry) {
        registry.register(CreativeCraftingEvents.GROUP);
    }

    private static void onTransformation(TransformationEvent event) {
        if (CreativeCraftingEvents.TRANSFORM.hasListeners(event.getType()))
            CreativeCraftingEvents.TRANSFORM.post(new TransformationKubeEvent(event), event.getType())
                    .applyCancel(event);
    }
}
