package com.gielinoriq;

import java.util.*;

/** Static base-skill and manually confirmed prerequisite lists; no quest scripts or game actions. */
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
    static final class Report {
        final Target target;
        final List<Requirement> requirements;
        final long met,unknown,confirmed;
        Report(Target target,List<Requirement> requirements,Set<String> confirmations) {
            this.target=target;
            this.requirements=List.copyOf(requirements);
            this.met=requirements.stream().filter(Requirement::met).count();
            this.unknown=requirements.stream().filter(r -> r.actual==null).count();
            this.confirmed=target.conditions.stream().filter(c -> confirmations.contains(c.id)).count();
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
        List<Requirement> requirements=new ArrayList<>();
        target.levels.forEach((skill,required)->{
            Integer actual=levels.get(skill), currentXp=xp.get(skill);
            requirements.add(new Requirement(skill,required,actual==null || actual<1?null:actual,
                currentXp==null || currentXp<0?null:currentXp));
        });
        requirements.sort(Comparator.comparing((Requirement r)->r.met())
            .thenComparing((Requirement r)->r.actual==null?0:1)
            .thenComparingInt(Requirement::missingLevels).thenComparing(r->r.skill));
        return new Report(target,requirements,confirmations);
    }
}
