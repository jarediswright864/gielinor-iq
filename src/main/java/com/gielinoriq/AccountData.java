package com.gielinoriq;

import java.util.*;

final class AccountData {
    static final class Stack {
        final int id;
        final String name;
        final long quantity, price;
        Stack(int id, String name, long quantity, long price) {
            this.id = id; this.name = name; this.quantity = quantity; this.price = price;
        }
        long value() { return Planner.safeMultiply(quantity, price); }
    }
    static final class Bank {
        final long updated, total, cash;
        final int unpriced;
        final List<Stack> items;
        Bank(long updated, List<Stack> stacks) {
            this.updated = updated;
            List<Stack> sorted = new ArrayList<>(stacks);
            sorted.sort(Comparator.comparingLong(Stack::value).reversed().thenComparingInt(s -> s.id));
            items = Collections.unmodifiableList(sorted);
            long v=0, c=0; int u=0;
            for (Stack s : items) {
                v=Planner.safeAdd(v,s.value());
                if (s.id==995 || s.id==13204) c=Planner.safeAdd(c,s.value());
                if(s.price==0) u++;
            }
            total=v; cash=c; unpriced=u;
        }
    }
    static final class Skills {
        final long updated;
        final Map<String,Integer> levels, xp;
        Skills(long updated, Map<String,Integer> levels, Map<String,Integer> xp) {
            if(updated<=0 || levels.isEmpty() || !levels.keySet().equals(xp.keySet())) throw new IllegalArgumentException("Invalid skill snapshot");
            for(String skill:levels.keySet()) {
                if(!skill.matches("[A-Z_]{1,40}") || levels.get(skill)<1 || levels.get(skill)>126 || xp.get(skill)<0 || xp.get(skill)>200_000_000)
                    throw new IllegalArgumentException("Invalid skill values");
            }
            this.updated=updated;
            this.levels=Collections.unmodifiableMap(new LinkedHashMap<>(levels));
            this.xp=Collections.unmodifiableMap(new LinkedHashMap<>(xp));
        }
        boolean sameValues(Skills other) {
            return other!=null && levels.equals(other.levels) && xp.equals(other.xp);
        }
    }
    static final class Advisory {
        final Set<Integer> equipped; // null = unavailable
        final String currentWeapon;
        final Map<Integer,Long> prices;
        final long priceUpdated;
        final Map<GearPlanner.Slot,GearPlanner.Worn> slots;
        Advisory(Set<Integer> equipped,String currentWeapon,Map<Integer,Long> prices,long priceUpdated) {
            this(equipped,currentWeapon,prices,priceUpdated,Map.of());
        }
        Advisory(Set<Integer> equipped,String currentWeapon,Map<Integer,Long> prices,long priceUpdated,Map<GearPlanner.Slot,GearPlanner.Worn> slots) {
            this.slots=Map.copyOf(slots);
            this.equipped=equipped==null?null:Set.copyOf(equipped);
            this.currentWeapon=currentWeapon;
            this.prices=Map.copyOf(prices); this.priceUpdated=priceUpdated;
        }
    }
    final String name;
    final Map<String,Integer> levels, xp, sessionBySkill;
    final Bank bank;
    final long sessionXp;
    final long skillUpdated;
    final Set<String> confirmations;
    final Advisory advisory;
    final QuestProgress quests;
    final AchievementProgress achievements;
    final boolean membersWorld;
    final Set<Integer> wishlist;
    final BankHistory history;
    AccountData(String name, Skills skills, Bank bank, Map<String,Integer> sessionBySkill) {
        this(name,skills,bank,sessionBySkill,Set.of(),new Advisory(null,null,Map.of(),0));
    }
    AccountData(String name, Skills skills, Bank bank, Map<String,Integer> sessionBySkill,Set<String> confirmations,Advisory advisory) {
        this(name,skills,bank,sessionBySkill,confirmations,advisory,QuestProgress.EMPTY);
    }
    AccountData(String name, Skills skills, Bank bank, Map<String,Integer> sessionBySkill,Set<String> confirmations,Advisory advisory,QuestProgress quests) {
        this(name,skills,bank,sessionBySkill,confirmations,advisory,quests,AchievementProgress.EMPTY,false);
    }
    AccountData(String name, Skills skills, Bank bank, Map<String,Integer> sessionBySkill,Set<String> confirmations,Advisory advisory,QuestProgress quests,AchievementProgress achievements,boolean membersWorld) {
        this(name,skills,bank,sessionBySkill,confirmations,advisory,quests,achievements,membersWorld,Set.of());
    }
    AccountData(String name, Skills skills, Bank bank, Map<String,Integer> sessionBySkill,Set<String> confirmations,Advisory advisory,QuestProgress quests,AchievementProgress achievements,boolean membersWorld,Set<Integer> wishlist) {
        this(name,skills,bank,sessionBySkill,confirmations,advisory,quests,achievements,membersWorld,wishlist,BankHistory.fromBank(bank));
    }
    AccountData(String name, Skills skills, Bank bank, Map<String,Integer> sessionBySkill,Set<String> confirmations,Advisory advisory,QuestProgress quests,AchievementProgress achievements,boolean membersWorld,Set<Integer> wishlist,BankHistory history) {
        this.history=Objects.requireNonNull(history);
        this.wishlist=GearPlanner.validWishlist(wishlist);
        this.confirmations=Set.copyOf(confirmations); this.advisory=advisory; this.quests=quests; this.achievements=achievements; this.membersWorld=membersWorld;
        this.name=name; this.levels=skills.levels; this.xp=skills.xp; this.skillUpdated=skills.updated; this.bank=bank;
        this.sessionBySkill=Collections.unmodifiableMap(new LinkedHashMap<>(sessionBySkill));
        this.sessionXp=sessionBySkill.values().stream().mapToLong(Integer::longValue).sum();
    }
    int totalLevel() { return levels.values().stream().mapToInt(Integer::intValue).sum(); }
    long totalXp() { return xp.values().stream().mapToLong(Integer::longValue).sum(); }
}
