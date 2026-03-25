package com.tilleygp;

import net.runelite.client.RuneLite;
import net.runelite.client.externalplugins.ExternalPluginManager;

public class TilleyGPPluginTest
{
    public static void main(String[] args) throws Exception
    {
        ExternalPluginManager.loadBuiltin(TilleyGPPlugin.class);
        RuneLite.main(args);
    }
}
