package com.gielinoriq;
import net.runelite.client.RuneLite;
import net.runelite.client.externalplugins.ExternalPluginManager;
public class GielinorIqLauncher {
    @SuppressWarnings("unchecked")
    public static void main(String[] args) throws Exception {
        ExternalPluginManager.loadBuiltin(GielinorIqPlugin.class);
        RuneLite.main(args);
    }
}
