package com.gielinoriq;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.StandardCopyOption;
import net.runelite.client.util.Filepath;

/** Uses the Plugin Hub-approved, plugin-rooted file API. No unchecked paths. */
final class RuneLiteProfileStorage implements AccountStore.Storage {
    private final Filepath root;
    RuneLiteProfileStorage(Filepath root) { this.root=root.rooted(); }

    private Filepath profile(String filename) throws IOException {
        if(!filename.matches("[0-9a-f]{1,16}\\.properties")) throw new IOException("Invalid local profile filename");
        return root.joinSegment(filename);
    }
    @Override public String read(String filename) throws IOException {
        Filepath file=profile(filename);
        if(!file.exists()) return null;
        if(!file.isFile() || file.size()>AccountStore.MAX_PROFILE_CHARS*4L) throw new IOException("Invalid or oversized local profile");
        StringBuilder text=new StringBuilder();
        try(BufferedReader reader=file.openBufferedReader()) {
            char[] buffer=new char[4096]; int n;
            while((n=reader.read(buffer))!=-1) {
                if(text.length()+n>AccountStore.MAX_PROFILE_CHARS) throw new IOException("Profile too large");
                text.append(buffer,0,n);
            }
        }
        return text.toString();
    }
    @Override public void write(String filename,String contents) throws IOException {
        Filepath target=profile(filename);
        root.createDirectories();
        Filepath tmp=root.createTempFile("gielinor-iq-",".tmp");
        try {
            tmp.write(contents);
            try { tmp.moveTo(target,StandardCopyOption.REPLACE_EXISTING,StandardCopyOption.ATOMIC_MOVE); }
            catch(AtomicMoveNotSupportedException e) { tmp.moveTo(target,StandardCopyOption.REPLACE_EXISTING); }
        } finally { tmp.deleteIfExists(); }
    }
}
