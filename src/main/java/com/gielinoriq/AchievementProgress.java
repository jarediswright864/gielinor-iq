package com.gielinoriq;

import java.util.*;

/** Transient, local journal counters. No combat instructions or game actions. */
final class AchievementProgress {
    static final List<String> REGIONS=List.of("Ardougne","Desert","Falador","Fremennik","Kandarin","Karamja","Kourend & Kebos","Lumbridge & Draynor","Morytania","Varrock","Western Provinces","Wilderness");
    static final List<String> TIERS=List.of("Easy","Medium","Hard","Elite");
    static final List<String> COMBAT_TIERS=List.of("Easy","Medium","Hard","Elite","Master","Grandmaster");
    static final AchievementProgress EMPTY=new AchievementProgress(Map.of(),Map.of(),null,null,null);
    final Map<String,Boolean> diaries;
    final Map<String,Integer> combatTasks;
    final Integer combatPoints, collectionCount, collectionMax;
    AchievementProgress(Map<String,Boolean> diaries,Map<String,Integer> combatTasks,Integer points,Integer count,Integer max) {
        this.diaries=Map.copyOf(diaries); this.combatTasks=Map.copyOf(combatTasks);
        combatPoints=points;
        boolean valid=count!=null && max!=null && count>=0 && max>0 && count<=max;
        collectionCount=valid?count:null; collectionMax=valid?max:null;
    }
    static String key(String region,String tier) { return region+"/"+tier; }
    int completedDiaries() { return (int)diaries.values().stream().filter(Boolean.TRUE::equals).count(); }
    int completedIn(String region) { return (int)TIERS.stream().filter(t->Boolean.TRUE.equals(diaries.get(key(region,t)))).count(); }
    int knownIn(String region) { return (int)TIERS.stream().filter(t->diaries.containsKey(key(region,t))).count(); }
    Integer totalCombatTasks() {
        return combatTasks.size()==COMBAT_TIERS.size()?combatTasks.values().stream().mapToInt(Integer::intValue).sum():null;
    }
    String nextDiaryRegion() {
        return REGIONS.stream().filter(r->knownIn(r)==4 && completedIn(r)<4)
            .sorted(Comparator.comparingInt((String r)->completedIn(r)).reversed().thenComparing(r->r)).findFirst().orElse(null);
    }
    String nextDiaryTier(String region) {
        return TIERS.stream().filter(t->Boolean.FALSE.equals(diaries.get(key(region,t)))).findFirst().orElse(null);
    }
}
