package com.gielinoriq;

import java.util.*;

/** Planning only: no game input, no trades, no inference about actual spendable funds beyond the last snapshot. */
final class EconomyIntelligence {
    private EconomyIntelligence() {}
    static Long availableCash(AccountData.Bank bank,Planner.Goal goal) {
        if(bank==null) return null;
        return Math.max(0,bank.cash-(goal==null?0:goal.saved));
    }
    static final class Wishlist {
        final List<GearPlanner.Result> entries;
        final long knownCost;
        final int owned,unknown,nonMarket,unpriced,priced;
        Wishlist(List<GearPlanner.Result> entries,long knownCost,int owned,int unknown,int nonMarket,int unpriced,int priced) {
            this.entries=List.copyOf(entries); this.knownCost=knownCost; this.owned=owned;
            this.unknown=unknown; this.nonMarket=nonMarket; this.unpriced=unpriced; this.priced=priced;
        }
        Long remaining(Long budget) {
            return budget==null || unknown>0 || unpriced>0?null:Math.max(0,knownCost-budget);
        }
    }
    static Wishlist wishlist(AccountData data,Long budget) {
        List<GearPlanner.Result> rows=new ArrayList<>();
        long known=0; int owned=0,unknown=0,nonMarket=0,unpriced=0,priced=0;
        for(GearPlanner.Entry item:GearPlanner.ENTRIES) if(data.wishlist.contains(item.id)) {
            GearPlanner.Result r=new GearPlanner.Result(item,data,budget==null?0:budget,data.membersWorld,false);
            rows.add(r);
            if(r.ownership==EquipmentAdvisor.Ownership.EQUIPPED || r.ownership==EquipmentAdvisor.Ownership.IN_BANK) owned++;
            else if(!item.tradeable) nonMarket++;
            else if(r.ownership==EquipmentAdvisor.Ownership.UNKNOWN) unknown++;
            else if(r.price==null) unpriced++;
            else { known=Planner.safeAdd(known,r.price); priced++; }
        }
        return new Wishlist(rows,known,owned,unknown,nonMarket,unpriced,priced);
    }
    static List<GearPlanner.Result> affordable(AccountData data,Long budget,EquipmentAdvisor.Style style,boolean self) {
        if(budget==null || budget<0 || self || data.bank==null || data.advisory.equipped==null) return List.of();
        List<GearPlanner.Result> candidates=new ArrayList<>();
        for(GearPlanner.Entry e:GearPlanner.ENTRIES) if(e.style==style && e.tradeable) {
            GearPlanner.Result r=new GearPlanner.Result(e,data,budget,data.membersWorld,false);
            if(r.checksMet() && r.ownership==EquipmentAdvisor.Ownership.NOT_SEEN && r.budget==EquipmentAdvisor.BudgetStatus.WITHIN_BUDGET)
                candidates.add(r);
        }
        candidates.sort(Comparator.comparingLong((GearPlanner.Result r)->r.price).thenComparing(r->r.entry.name));
        return List.copyOf(candidates);
    }
}
