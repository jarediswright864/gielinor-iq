package com.gielinoriq;

import java.util.*;

/** Curated, passive equipment reference. No combat simulation or game actions. */
final class GearPlanner {
    enum Slot { HEAD, CAPE, AMULET, WEAPON, BODY, SHIELD, LEGS, GLOVES, BOOTS, RING, AMMO }
    static final class Worn {
        final int id;
        final String name;
        Worn(int id,String name) { this.id=id; this.name=name; }
    }
    static final class Entry {
        final int id;
        final String name, quest, note;
        final Slot slot;
        final EquipmentAdvisor.Style style;
        final boolean members, tradeable;
        final Map<String,Integer> levels;
        Entry(int id,String name,Slot slot,EquipmentAdvisor.Style style,boolean members,boolean tradeable,Map<String,Integer> levels,String quest,String note) {
            this.id=id; this.name=name; this.slot=slot; this.style=style; this.members=members; this.tradeable=tradeable;
            this.levels=Map.copyOf(levels); this.quest=quest; this.note=note;
        }
        public String toString() { return name; }
    }
    private static final EquipmentAdvisor.Style M=EquipmentAdvisor.Style.MELEE,R=EquipmentAdvisor.Style.RANGED,G=EquipmentAdvisor.Style.MAGIC;
    private static Entry item(int id,String name,Slot slot,EquipmentAdvisor.Style style,boolean members,Map<String,Integer> levels) {
        return new Entry(id,name,slot,style,members,true,levels,null,"");
    }
    static final List<Entry> ENTRIES=catalog();
    private static List<Entry> catalog() {
        List<Entry> out=new ArrayList<>();
        for(EquipmentAdvisor.Option o:EquipmentAdvisor.OPTIONS)
            out.add(new Entry(o.id,o.name,Slot.WEAPON,o.style,o.members,true,o.levels,o.id==4587?"MONKEY_MADNESS_I":null,o.condition));
        out.addAll(List.of(
            item(26219,"Osmumten's fang",Slot.WEAPON,M,true,Map.of("ATTACK",82)),
            item(1163,"Rune full helm",Slot.HEAD,M,false,Map.of("DEFENCE",40)),
            new Entry(1127,"Rune platebody",Slot.BODY,M,false,true,Map.of("DEFENCE",40),"DRAGON_SLAYER_I","Dragon Slayer I completion"),
            item(1079,"Rune platelegs",Slot.LEGS,M,false,Map.of("DEFENCE",40)),
            item(1201,"Rune kiteshield",Slot.SHIELD,M,false,Map.of("DEFENCE",40)),
            new Entry(10551,"Fighter torso",Slot.BODY,M,true,false,Map.of("DEFENCE",40),null,"Barbarian Assault reward; not a GE purchase."),
            item(11832,"Bandos chestplate",Slot.BODY,M,true,Map.of("DEFENCE",65)),
            item(11834,"Bandos tassets",Slot.LEGS,M,true,Map.of("DEFENCE",65)),
            item(11840,"Dragon boots",Slot.BOOTS,M,true,Map.of("DEFENCE",60)),
            item(6737,"Berserker ring",Slot.RING,M,true,Map.of()),
            item(11785,"Armadyl crossbow",Slot.WEAPON,R,true,Map.of("RANGED",70)),
            item(2503,"Black d'hide body",Slot.BODY,R,true,Map.of("RANGED",70,"DEFENCE",40)),
            item(2497,"Black d'hide chaps",Slot.LEGS,R,true,Map.of("RANGED",70)),
            item(2491,"Black d'hide vambraces",Slot.GLOVES,R,true,Map.of("RANGED",70)),
            item(11826,"Armadyl helmet",Slot.HEAD,R,true,Map.of("RANGED",70,"DEFENCE",70)),
            item(11828,"Armadyl chestplate",Slot.BODY,R,true,Map.of("RANGED",70,"DEFENCE",70)),
            item(11830,"Armadyl chainskirt",Slot.LEGS,R,true,Map.of("RANGED",70,"DEFENCE",70)),
            item(2577,"Ranger boots",Slot.BOOTS,R,true,Map.of("RANGED",40)),
            item(6733,"Archers ring",Slot.RING,R,true,Map.of()),
            item(4089,"Mystic hat",Slot.HEAD,G,true,Map.of("MAGIC",40,"DEFENCE",20)),
            item(4091,"Mystic robe top",Slot.BODY,G,true,Map.of("MAGIC",40,"DEFENCE",20)),
            item(4093,"Mystic robe bottom",Slot.LEGS,G,true,Map.of("MAGIC",40,"DEFENCE",20)),
            item(4095,"Mystic gloves",Slot.GLOVES,G,true,Map.of("MAGIC",40,"DEFENCE",20)),
            item(4097,"Mystic boots",Slot.BOOTS,G,true,Map.of("MAGIC",40,"DEFENCE",20)),
            item(4708,"Ahrim's hood",Slot.HEAD,G,true,Map.of("MAGIC",70,"DEFENCE",70)),
            item(4712,"Ahrim's robetop",Slot.BODY,G,true,Map.of("MAGIC",70,"DEFENCE",70)),
            item(4714,"Ahrim's robeskirt",Slot.LEGS,G,true,Map.of("MAGIC",70,"DEFENCE",70)),
            item(12002,"Occult necklace",Slot.AMULET,G,true,Map.of("MAGIC",70)),
            item(6731,"Seers ring",Slot.RING,G,true,Map.of())
        ));
        return List.copyOf(out);
    }
    static Set<Integer> validWishlist(Set<Integer> input) {
        Set<Integer> out=new TreeSet<>();
        for(Entry e:ENTRIES) if(input.contains(e.id)) out.add(e.id);
        return Collections.unmodifiableSet(out);
    }
    static Set<Integer> priceIds() {
        Set<Integer> ids=new HashSet<>();
        for(Entry e:ENTRIES) if(e.tradeable) ids.add(e.id);
        return Set.copyOf(ids);
    }
    static final class Result {
        final Entry entry;
        final EquipmentAdvisor.Ownership ownership;
        final QuestProgress.State quest;
        final List<String> missing;
        final boolean membersBlocked;
        final Long price;
        final EquipmentAdvisor.BudgetStatus budget;
        Result(Entry e,AccountData data,long amount,boolean members,boolean self) {
            entry=e;
            Set<Integer> worn=data.advisory.equipped;
            ownership=worn!=null && worn.contains(e.id)?EquipmentAdvisor.Ownership.EQUIPPED:
                data.bank!=null && data.bank.items.stream().anyMatch(s->s.id==e.id)?EquipmentAdvisor.Ownership.IN_BANK:
                worn==null || data.bank==null?EquipmentAdvisor.Ownership.UNKNOWN:EquipmentAdvisor.Ownership.NOT_SEEN;
            List<String> needs=new ArrayList<>();
            new TreeMap<>(e.levels).forEach((skill,target)->{
                Integer level=data.levels.get(skill);
                if(level==null||level<target) needs.add(skill+" "+(level==null?"?":level)+"/"+target);
            });
            missing=List.copyOf(needs); membersBlocked=e.members&&!members;
            quest=data.quests.state(e.quest);
            Long cached=data.advisory.prices.get(e.id);
            price=!self && e.tradeable && cached!=null && cached>0?cached:null;
            budget=ownership==EquipmentAdvisor.Ownership.EQUIPPED||ownership==EquipmentAdvisor.Ownership.IN_BANK?EquipmentAdvisor.BudgetStatus.OWNED:
                self||!e.tradeable?EquipmentAdvisor.BudgetStatus.SELF_SUFFICIENT:
                price==null?EquipmentAdvisor.BudgetStatus.UNKNOWN:price<=amount?EquipmentAdvisor.BudgetStatus.WITHIN_BUDGET:EquipmentAdvisor.BudgetStatus.ABOVE_BUDGET;
        }
        boolean checksMet() { return !membersBlocked && missing.isEmpty() && (entry.quest==null || quest==QuestProgress.State.FINISHED); }
    }
    static List<Result> evaluate(AccountData data,EquipmentAdvisor.Style style,Slot slot,long amount,boolean members,boolean self,boolean withinBudget) {
        if(amount<0) throw new IllegalArgumentException("Negative budget");
        List<Result> out=new ArrayList<>();
        for(Entry e:ENTRIES) if(e.style==style && e.slot==slot) {
            Result r=new Result(e,data,amount,members,self);
            if(!withinBudget || self || r.budget==EquipmentAdvisor.BudgetStatus.OWNED || r.budget==EquipmentAdvisor.BudgetStatus.WITHIN_BUDGET) out.add(r);
        }
        out.sort(Comparator.comparing((Result r)->!r.checksMet()).thenComparing(r->r.budget).thenComparing(r->r.entry.name));
        return List.copyOf(out);
    }
}
