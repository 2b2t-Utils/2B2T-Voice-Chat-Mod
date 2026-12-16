package dev.vcmod.mc;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.SemanticVersion;
import net.fabricmc.loader.api.Version;
import net.fabricmc.loader.api.VersionParsingException;

public final class VcModClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        Version minecraft = FabricLoader.getInstance().getModContainer("minecraft")
                .orElseThrow(() -> new IllegalStateException("VC Mod: Minecraft not found"))
                .getMetadata().getVersion();
        String glue = "dev.vcmod.mc." + variant(minecraft) + ".VcModClient";
        try {
            ((ClientModInitializer) Class.forName(glue).getDeclaredConstructor().newInstance()).onInitializeClient();
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("VC Mod: missing " + glue + " for Minecraft " + minecraft.getFriendlyString(), e);
        }
    }

    static String variant(Version minecraft) {
        if (atLeast(minecraft, "26.4")) {
            return "v26_4";
        }
        if (atLeast(minecraft, "26.3")) {
            return "v26_3";
        }
        return "v26_2";
    }

    private static boolean atLeast(Version version, String floor) {
        try {
            return version.compareTo(SemanticVersion.parse(floor)) >= 0;
        } catch (VersionParsingException e) {
            throw new IllegalStateException(e);
        }
    }
}
