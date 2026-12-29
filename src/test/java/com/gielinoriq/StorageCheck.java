package com.gielinoriq;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;

@PluginDescriptor(name="Gielinor IQ storage test", internalName="gielinor-iq-test")
public final class StorageCheck extends Plugin {
    public static void main(String[] args) throws Exception {
        // No game client is launched. Isolate the plugin's data in a fresh temporary home.
        Path home=Files.createTempDirectory("gielinor-iq-qa-");
        System.setProperty("user.home",home.toString());
        try {
            RuneLiteProfileStorage storage=new RuneLiteProfileStorage(new StorageCheck().getPluginDirectory());
            if(storage.read("5.properties")!=null) throw new AssertionError("Expected new profile");
            storage.write("5.properties","schema=2");
            if(!"schema=2".equals(storage.read("5.properties"))) throw new AssertionError("Read/write mismatch");
            storage.write("5.properties","schema=2\ngoal.name=Example");
            if(!storage.read("5.properties").contains("Example")) throw new AssertionError("Atomic replacement failed");
            try { storage.write("../outside.properties","invalid"); throw new AssertionError("Invalid filename accepted"); }
            catch(IOException expected) { }
            if(Files.exists(home.resolve("outside.properties"))) throw new AssertionError("Unexpected outside write");
            System.out.println("PASS: rooted storage round trip, replacement, and traversal rejection");
        } finally {
            try(java.util.stream.Stream<Path> paths=Files.walk(home)) {
                for(Path p: paths.sorted(Comparator.reverseOrder()).toArray(Path[]::new)) Files.delete(p);
            }
        }
    }
}
