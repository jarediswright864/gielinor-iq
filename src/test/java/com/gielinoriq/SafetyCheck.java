package com.gielinoriq;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.regex.*;

/** Local development-only regression guard; not an official compliance or security scanner. */
public final class SafetyCheck {
    private static final Set<String> CLIENT_READS=Set.of(
        "getAccountHash","getGameState","getLocalPlayer","getRealSkillLevel",
        "getSkillExperience","getWorldType","getWidget","getItemContainer","getVarbitValue","getVarpValue"
    );
    private static final Pattern CLIENT_CALL=Pattern.compile("\\bclient\\s*\\.\\s*(\\w+)\\s*\\(");
    private static final Pattern FORBIDDEN=Pattern.compile(
        "\\b(?:Robot|KeyboardFocusManager|ProcessBuilder|Runtime|Unsafe|ObjectInputStream|ObjectOutputStream|JFileChooser|Desktop|LinkBrowser|"
        +"FileInputStream|FileOutputStream|FileReader|FileWriter|URLConnection|HttpURLConnection|HttpClient|Socket|ServerSocket|DatagramSocket|"
        +"ClassLoader|URLClassLoader|ScriptEventBuilder|OkHttpClient|Reflection|Files|Filepath\\.Unchecked)\\b"
        +"|java\\.lang\\.reflect|java\\.lang\\.management|com\\.sun\\.jna|org\\.lwjgl|java\\.net\\.|java\\.io\\.File\\b|java\\.nio\\.file\\.Files"
        +"|\\b(?:menuAction|runScript|hopToWorld|dispatchEvent|invokeMenuAction|setCanSendPackets|getPassword|getUsername|getOAuth|"
        +"setVarp|setVarbit|setWidget|setGameState|sendPacket|getDeclaredMethod|getDeclaredField|setAccessible)\\s*\\("
        +"|\\bSystem\\s*\\.\\s*(?:getenv|load|loadLibrary)\\s*\\("
        +"|\\bThread\\s*\\.\\s*(?:sleep|interrupt)\\s*\\("
    );
    public static void main(String[] args) throws Exception {
        Path root=Path.of("src/main/java");
        Set<String> reads=new TreeSet<>(); int files=0;
        try(java.util.stream.Stream<Path> paths=Files.walk(root)) {
            for(Path file:paths.filter(p->p.toString().endsWith(".java")).toArray(Path[]::new)) {
                files++;
                String code=Files.readString(file);
                // Remove comments, including the prose that documents prohibited practices.
                code=code.replaceAll("(?s)/\\*.*?\\*/","").replaceAll("(?m)//.*$","");
                Matcher forbidden=FORBIDDEN.matcher(code);
                if(forbidden.find()) throw new AssertionError(file+": flagged "+forbidden.group());
                Matcher calls=CLIENT_CALL.matcher(code);
                while(calls.find()) {
                    String method=calls.group(1);
                    if(!CLIENT_READS.contains(method)) throw new AssertionError(file+": review game client API "+method);
                    if((method.equals("getVarbitValue")||method.equals("getVarpValue")) && !file.getFileName().toString().equals("RuneLiteSnapshotReader.java"))
                        throw new AssertionError("Achievement reads must remain in adapter");
                    reads.add(method);
                }
            }
        }
        if(files==0 || reads.isEmpty()) throw new AssertionError("No production sources scanned");
        String descriptor=Files.readString(root.resolve("com/gielinoriq/GielinorIqPlugin.java"));
        if(Pattern.compile("\\benabledByDefault\\s*=\\s*false\\b").matcher(descriptor).find() || !descriptor.contains("internalName=\"gielinor-iq\""))
            throw new AssertionError("Expected standard Plugin Hub enablement and fixed storage scope");
        System.out.println("PASS: source regression guard scanned "+files+" production files; client reads: "+reads);
    }
}
