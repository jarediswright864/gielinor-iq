package com.gielinoriq;

import java.util.*;

/** Static weapon shopping shortlist; not a DPS calculator or a combat helper. */
final class EquipmentAdvisor {
    private EquipmentAdvisor() {}
    enum Style { MELEE, RANGED, MAGIC }
    enum Ownership { EQUIPPED, IN_BANK, NOT_SEEN, UNKNOWN }
    enum BudgetStatus { OWNED, WITHIN_BUDGET, ABOVE_BUDGET, UNKNOWN, SELF_SUFFICIENT }
    static final class Option {
        final int id;
        final String name,condition;
        final Style style;
        final boolean members;
        final Map<String,Integer> levels;
        Option(int id,String name,Style style,boolean members,Map<String,Integer> levels,String condition) {
            this.id=id; this.name=name; this.style=style; this.members=members;
            this.levels=Collections.unmodifiableMap(new TreeMap<>(levels)); this.condition=condition;
        }
    }
    static final List<Option> OPTIONS=List.of(
        new Option(1333,"Rune scimitar",Style.MELEE,false,Map.of("ATTACK",40),""),
        new Option(4587,"Dragon scimitar",Style.MELEE,true,Map.of("ATTACK",60),"Monkey Madness I completion required"),
        new Option(4151,"Abyssal whip",Style.MELEE,true,Map.of("ATTACK",70),""),
        new Option(853,"Maple shortbow",Style.RANGED,false,Map.of("RANGED",30),""),
        new Option(861,"Magic shortbow",Style.RANGED,true,Map.of("RANGED",50),""),
        new Option(9185,"Rune crossbow",Style.RANGED,true,Map.of("RANGED",61),""),
        new Option(21902,"Dragon crossbow",Style.RANGED,true,Map.of("RANGED",64),""),
        new Option(1381,"Staff of air",Style.MAGIC,false,Map.of(),""),
        new Option(1397,"Air battlestaff",Style.MAGIC,true,Map.of("ATTACK",30,"MAGIC",30),""),
        new Option(1405,"Mystic air staff",Style.MAGIC,true,Map.of("ATTACK",40,"MAGIC",40),"")
    );
    static final class Result {
        final Option option;
        final Ownership ownership;
        final BudgetStatus budgetStatus;
        final Long price;
        final List<String> missing;
        final boolean membershipBlocked;
        Result(Option option,Ownership ownership,BudgetStatus budgetStatus,Long price,List<String> missing,boolean membershipBlocked) {
            this.option=option; this.ownership=ownership; this.budgetStatus=budgetStatus; this.price=price;
            this.missing=List.copyOf(missing); this.membershipBlocked=membershipBlocked;
        }
        boolean listedLevelsMet() { return missing.isEmpty(); }
    }
    static List<Result> evaluate(Style style,Map<String,Integer> levels,Set<Integer> equipped,AccountData.Bank bank,
                                 Map<Integer,Long> prices,long budget,boolean members,boolean selfSufficient) {
        if(budget<0) throw new IllegalArgumentException("Negative budget");
        List<Result> results=new ArrayList<>();
        Set<Integer> bankIds=new HashSet<>();
        if(bank!=null) for(AccountData.Stack stack:bank.items) bankIds.add(stack.id);
        for(Option option:OPTIONS) {
            if(option.style!=style) continue;
            List<String> missing=new ArrayList<>();
            option.levels.forEach((skill,target)->{
                Integer current=levels.get(skill);
                if(current==null || current<target) missing.add(skill+" "+(current==null?"?":current)+"/"+target);
            });
            Ownership ownership=equipped!=null && equipped.contains(option.id)?Ownership.EQUIPPED:
                bankIds.contains(option.id)?Ownership.IN_BANK:bank==null || equipped==null?Ownership.UNKNOWN:Ownership.NOT_SEEN;
            Long price=prices.get(option.id);
            if(price!=null && price<=0) price=null;
            BudgetStatus status=ownership==Ownership.EQUIPPED || ownership==Ownership.IN_BANK?BudgetStatus.OWNED:
                selfSufficient?BudgetStatus.SELF_SUFFICIENT:price==null?BudgetStatus.UNKNOWN:
                price<=budget?BudgetStatus.WITHIN_BUDGET:BudgetStatus.ABOVE_BUDGET;
            results.add(new Result(option,ownership,status,price,missing,option.members&&!members));
        }
        results.sort(Comparator.comparing((Result r)->r.membershipBlocked||!r.listedLevelsMet())
            .thenComparing(r->r.budgetStatus)
            .thenComparingLong(r->selfSufficient || r.price==null?Long.MAX_VALUE:r.price));
        return List.copyOf(results);
    }
}
