package com.gielinoriq;

import java.util.*;
import java.util.function.*;

/** Pure snapshot assembly; adapters resolve RuneLite IDs and cached prices on the client thread. */
final class BankAssembler {
    private BankAssembler() {}
    static final class Entry {
        final int id;
        final long quantity;
        Entry(int id,long quantity) { this.id=id; this.quantity=quantity; }
    }
    static AccountData.Bank assemble(long time,List<Entry> entries,IntPredicate excluded,IntUnaryOperator canonical,
                                     IntFunction<String> names,IntToLongFunction prices) {
        Map<Integer,Long> quantities=new HashMap<>();
        for(Entry entry:entries) {
            if(entry.id<=0 || entry.quantity<=0 || excluded.test(entry.id)) continue;
            int id=canonical.applyAsInt(entry.id);
            if(id>0) quantities.merge(id,entry.quantity,Planner::safeAdd);
        }
        List<AccountData.Stack> result=new ArrayList<>();
        quantities.forEach((id,quantity) -> {
            long price=Math.max(0,prices.applyAsLong(id));
            String name=names.apply(id);
            result.add(new AccountData.Stack(id,name==null?"Item "+id:name,quantity,price));
        });
        return new AccountData.Bank(time,result);
    }
}
