package com.gielinoriq;

import java.util.*;

/** Static base-skill and quest-journal / manual prerequisite lists. */
final class Progression {
    private Progression() {}
    static final class Condition {
        final String id, label;
        Condition(String id,String label) { this.id=id; this.label=label; }
        @Override public String toString() { return label; }
    }
    static final class Target {
        final String id,name,note;
        final Map<String,Integer> levels;
        final List<Condition> conditions;
        Target(String id,String name,String note,Map<String,Integer> levels,String... conditions) {
            this.id=id; this.name=name; this.note=note;
            this.levels=Collections.unmodifiableMap(new TreeMap<>(levels));
            List<Condition> list=new ArrayList<>();
            for(int i=0;i<conditions.length;i++) list.add(new Condition(id+"."+i,conditions[i]));
            this.conditions=List.copyOf(list);
        }
        @Override public String toString() { return name; }
    }
    static final class Requirement {
        final String skill;
        final int required;
        final Integer actual, currentXp;
        Requirement(String skill,int required,Integer actual,Integer currentXp) {
            this.skill=skill; this.required=required; this.actual=actual; this.currentXp=currentXp;
        }
        boolean met() { return actual!=null && actual>=required; }
        int missingLevels() { return actual==null?0:Math.max(0,required-actual); }
        Integer missingXp() {
            if(met()) return 0;
            if(actual==null || currentXp==null) return null;
            return Math.max(0,xpForLevel(required)-currentXp);
        }
    }
    private static final Map<String,String> QUESTS=Map.of("sote","SONG_OF_THE_ELVES","ds2","DRAGON_SLAYER_II","mm2","MONKEY_MADNESS_II","sotf","SINS_OF_THE_FATHER");
    private static final Map<String,String> PREREQUISITES=Map.ofEntries(
        Map.entry("sote.0","MOURNINGS_END_PART_II"),Map.entry("sote.1","MAKING_HISTORY"),
        Map.entry("ds2.1","LEGENDS_QUEST"),Map.entry("ds2.2","DREAM_MENTOR"),Map.entry("ds2.3","A_TAIL_OF_TWO_CATS"),
        Map.entry("ds2.4","ANIMAL_MAGNETISM"),Map.entry("ds2.5","GHOSTS_AHOY"),Map.entry("ds2.6","BONE_VOYAGE"),Map.entry("ds2.7","CLIENT_OF_KOUREND"),
        Map.entry("mm2.0","ENLIGHTENED_JOURNEY"),Map.entry("mm2.2","THE_EYES_OF_GLOUPHRIE"),
        Map.entry("mm2.3","RECIPE_FOR_DISASTER__KING_AWOWOGEI"),Map.entry("mm2.4","TROLL_STRONGHOLD"),Map.entry("mm2.5","WATCHTOWER"),
        Map.entry("sotf.0","VAMPYRE_SLAYER"),Map.entry("sotf.1","A_TASTE_OF_HOPE"));
    static QuestProgress.State state(Target t,QuestProgress quests) { return quests.state(QUESTS.get(t.id)); }
    static QuestProgress.State state(Condition c,QuestProgress quests) { return quests.state(PREREQUISITES.get(c.id)); }
    static boolean isQuest(Condition c) { return PREREQUISITES.containsKey(c.id); }
    static boolean met(Condition c,QuestProgress quests,Set<String> manual) {
        QuestProgress.State state=state(c,quests);
        return state==QuestProgress.State.FINISHED || (state==QuestProgress.State.UNKNOWN && manual.contains(c.id));
    }
    static String status(Condition c,QuestProgress quests,Set<String> manual) {
        switch(state(c,quests)) {
            case FINISHED: return "Complete (quest journal)";
            case IN_PROGRESS: return "In progress (quest journal)";
            case NOT_STARTED: return "Not started (quest journal)";
            default: return manual.contains(c.id)?"Confirmed manually":isQuest(c)?"Unknown — manual check":"Manual check";
        }
    }
    static final class Report {
        final Target target;
        final List<Requirement> requirements;
        final long met,unknown,confirmed;
        final QuestProgress.State questState;
        Report(Target target,List<Requirement> requirements,Set<String> confirmations,QuestProgress quests) {
            this.target=target; this.questState=state(target,quests);
            this.requirements=List.copyOf(requirements);
            this.met=requirements.stream().filter(Requirement::met).count();
            this.unknown=requirements.stream().filter(r -> r.actual==null).count();
            this.confirmed=target.conditions.stream().filter(c -> met(c,quests,confirmations)).count();
        }
        boolean skillsMet() { return met==requirements.size(); }
        boolean listedChecksMet() { return skillsMet() && confirmed==target.conditions.size(); }
    }
    static final List<Target> TARGETS=List.of(
        new Target("sote","Song of the Elves","Membership, quest items and other in-game conditions still apply.",
            Map.of("AGILITY",70,"CONSTRUCTION",70,"FARMING",70,"HERBLORE",70,"HUNTER",70,"MINING",70,"SMITHING",70,"WOODCUTTING",70),
            "Mourning's End Part II completed","Making History completed"),
        new Target("ds2","Dragon Slayer II","Check items and additional conditions in the official quest journal.",
            Map.of("MAGIC",75,"SMITHING",70,"MINING",68,"CRAFTING",62,"AGILITY",60,"THIEVING",60,"CONSTRUCTION",50,"HITPOINTS",50),
            "200 quest points","Legends' Quest completed","Dream Mentor completed","A Tail of Two Cats completed","Animal Magnetism completed","Ghosts Ahoy completed","Bone Voyage completed","Client of Kourend completed","Barbarian Training pyre ship progress","100 Museum Kudos"),
        new Target("mm2","Monkey Madness II","Check items and additional conditions in the quest journal.",
            Map.of("CRAFTING",70,"SLAYER",69,"HUNTER",60,"FIREMAKING",60,"AGILITY",55,"THIEVING",55),
            "Enlightened Journey completed","Gnome Stronghold balloon route unlocked","The Eyes of Glouphrie completed","Freeing King Awowogei completed","Troll Stronghold completed","Watchtower completed"),
        new Target("sotf","Sins of the Father","These include thresholds needed at different stages. Check all other conditions.",
            Map.of("WOODCUTTING",62,"FLETCHING",60,"CRAFTING",56,"AGILITY",52,"ATTACK",50,"SLAYER",50,"MAGIC",49),
            "Vampyre Slayer completed","A Taste of Hope completed")
    );
    static Set<String> validConfirmations(Set<String> input) {
        Set<String> valid=new TreeSet<>();
        for(Target t:TARGETS) for(Condition c:t.conditions) if(input.contains(c.id)) valid.add(c.id);
        return Collections.unmodifiableSet(valid);
    }
    static int xpForLevel(int level) {
        if(level<1 || level>99) throw new IllegalArgumentException("Level outside standard XP table");
        int total=0;
        for(int i=1;i<level;i++) total+=(int)Math.floor(i+300*Math.pow(2,i/7.0));
        return total/4;
    }
    static Report assess(Target target,Map<String,Integer> levels) {
        return assess(target,levels,Map.of(),Set.of());
    }
    static Report assess(Target target,Map<String,Integer> levels,Map<String,Integer> xp,Set<String> confirmations) {
        return assess(target,levels,xp,confirmations,QuestProgress.EMPTY);
    }
    static Report assess(Target target,Map<String,Integer> levels,Map<String,Integer> xp,Set<String> confirmations,QuestProgress quests) {
        List<Requirement> requirements=new ArrayList<>();
        target.levels.forEach((skill,required)->{
            Integer actual=levels.get(skill), currentXp=xp.get(skill);
            requirements.add(new Requirement(skill,required,actual==null || actual<1?null:actual,
                currentXp==null || currentXp<0?null:currentXp));
        });
        requirements.sort(Comparator.comparing((Requirement r)->r.met())
            .thenComparing((Requirement r)->r.actual==null?0:1)
            .thenComparingInt(Requirement::missingLevels).thenComparing(r->r.skill));
        return new Report(target,requirements,confirmations,quests);
    }
}
