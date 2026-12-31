package com.gielinoriq;

import java.util.*;
import java.io.IOException;

/** Synthetic offline tests only; no game login or real profiles. */
public final class EconomyCheck {
    private static int checks;
    private static void check(boolean value,String name) { if(!value) throw new AssertionError(name); checks++; }
    private static final long DAY=86_400_000L;
    private static AccountData.Bank bank(long time,long cash) {
        return new AccountData.Bank(time,List.of(new AccountData.Stack(995,"Coins",cash,1)));
    }
    private static AccountData data(AccountData.Bank bank,Set<Integer> equipped,Set<Integer> wishlist,Map<Integer,Long> prices,boolean members,BankHistory history) {
        return new AccountData("Synthetic",new AccountData.Skills(1,Map.of("ATTACK",82,"DEFENCE",65,"FLETCHING",70),Map.of("ATTACK",0,"DEFENCE",0,"FLETCHING",0)),
            bank,Map.of(),Set.of(),new AccountData.Advisory(equipped,null,prices,1),QuestProgress.EMPTY,AchievementProgress.EMPTY,members,wishlist,history);
    }
    public static void main(String[] args) throws Exception {
        BankHistory history=BankHistory.EMPTY.observe(bank(1,100)).observe(bank(2,200));
        check(history.points.size()==1 && history.points.get(0).total==200,"same UTC day replaced");
        check(history.observe(bank(1,10))==history,"clock rollback does not replace a later sample");
        history=history.observe(bank(3*DAY,250));
        check(history.points.size()==2 && history.points.get(1).day()==3,"missing days not fabricated");
        for(int i=4;i<110;i++) history=history.observe(bank(i*DAY,i));
        check(history.points.size()==90 && history.points.get(0).day()==20 && history.points.get(89).day()==109,"bounded history");
        check(history.recent(7).size()==7 && history.recent(7).get(0).day()==103,"range in observed days");
        check(history.newDay(bank(110*DAY,100)) && !history.newDay(bank(109*DAY+1,100)),"capture across midnight");
        try { new BankHistory(List.of(new BankHistory.Point(1,100,0,1,0),new BankHistory.Point(2,100,0,1,0))); throw new AssertionError("Duplicate day accepted"); }
        catch(IllegalArgumentException ok) { checks++; }
        check(EconomyIntelligence.availableCash(null,null)==null,"unknown cash");
        check(EconomyIntelligence.availableCash(bank(1,500),null)==500,"bank cash");
        Planner.Goal goal=new Planner.Goal("Reserve",1000,200,50);
        check(EconomyIntelligence.availableCash(bank(1,500),goal)==300,"reserve allocated savings");
        check(EconomyIntelligence.availableCash(bank(1,50),goal)==0,"reserve never creates negative cash");
        AccountData.Bank snapshot=new AccountData.Bank(1,List.of(new AccountData.Stack(995,"Coins",10000,1),new AccountData.Stack(11840,"Dragon boots",1,100)));
        Map<Integer,Long> prices=Map.of(11832,5000L,26219,9000L,1127,500L,11840,100L);
        AccountData d=data(snapshot,Set.of(4587),Set.of(4587,11840,11832,26219,10551,1127),prices,true,BankHistory.fromBank(snapshot));
        List<GearPlanner.Result> options=EconomyIntelligence.affordable(d,5000L,EquipmentAdvisor.Style.MELEE,false);
        check(options.stream().anyMatch(r->r.entry.id==11832),"affordable eligible candidate");
        check(options.stream().noneMatch(r->r.entry.id==26219 || r.entry.id==1127 || r.entry.id==11840),"over budget, unknown quest and owned excluded");
        check(EconomyIntelligence.affordable(d,null,EquipmentAdvisor.Style.MELEE,false).isEmpty(),"unknown funds");
        check(EconomyIntelligence.affordable(d,100000L,EquipmentAdvisor.Style.MELEE,true).isEmpty(),"self-sufficient market suppression");
        check(EconomyIntelligence.affordable(data(snapshot,Set.of(),Set.of(),prices,false,BankHistory.fromBank(snapshot)),100000L,EquipmentAdvisor.Style.MELEE,false)
            .stream().noneMatch(r->r.entry.members),"actual nonmember world gate");
        EconomyIntelligence.Wishlist w=EconomyIntelligence.wishlist(d,8000L);
        check(w.owned==2 && w.nonMarket==1 && w.priced==3 && w.knownCost==14500 && w.remaining(8000L)==6500,"wishlist subtotal, owned skip and gap");
        AccountData noBank=data(null,Set.of(),Set.of(11832),prices,true,BankHistory.EMPTY);
        check(EconomyIntelligence.wishlist(noBank,10000L).unknown==1 && EconomyIntelligence.wishlist(noBank,10000L).remaining(10000L)==null,"unknown ownership not priced as definitely missing");
        check(EconomyIntelligence.affordable(noBank,10000L,EquipmentAdvisor.Style.MELEE,false).isEmpty(),"unknown bank excludes candidates");
        AccountData unknownPrice=data(snapshot,Set.of(),Set.of(11832),Map.of(),true,BankHistory.fromBank(snapshot));
        check(EconomyIntelligence.wishlist(unknownPrice,10000L).unpriced==1 && EconomyIntelligence.wishlist(unknownPrice,10000L).remaining(10000L)==null,"missing price not zero");
        EconomyAdvisor.Recipe recipe=EconomyAdvisor.RECIPES.get(1);
        AccountData.Bank logs=new AccountData.Bank(1,List.of(new AccountData.Stack(1515,"Yew logs",75,100)));
        EconomyAdvisor.Estimate e=EconomyAdvisor.estimate(recipe,100,Map.of("FLETCHING",70),logs,Map.of(1515,100L,66,150L),true);
        check(e.inputCost==10000 && e.missingCost==2500 && e.outputValue==15000,"missing purchase cost vs opportunity cost");
        check(EconomyAdvisor.estimate(recipe,50,Map.of(),logs,Map.of(),true).missingCost==0,"fully banked material requires no purchase even without price");
        check(EconomyAdvisor.estimate(recipe,100,Map.of(),logs,Map.of(),true).missingCost==null,"unpriced missing material unknown");
        check(EconomyAdvisor.estimate(recipe,100,Map.of(),null,Map.of(1515,100L),true).missingCost==null,"unknown bank not zero");
        Map<String,String> files=new HashMap<>();
        AccountStore store=new AccountStore(new AccountStore.Storage() {
            public String read(String name) {return files.get(name);}
            public void write(String name,String value) {files.put(name,value);}
        });
        for(int schema=1;schema<=3;schema++) {
            String original="schema="+schema+"\nbank.time=1\nbank.count=1\nbank.0.id=995\nbank.0.name=Coins\nbank.0.qty=400\nbank.0.price=1\n"+
                "goal.name=Goal\ngoal.target=1000\ngoal.saved=200\ngoal.rate=25\nprogression.confirmed=ds2.0\ngear.wishlist=4587\n"+
                "skills.time=1\nskills.count=1\nskills.0.name=ATTACK\nskills.0.level=60\nskills.0.xp=100\n";
            files.put("a.properties",original);
            AccountStore.Saved saved=store.load(10);
            check(saved.history.points.size()==1 && saved.history.points.get(0).total==400 && files.get("a.properties").equals(original),"legacy history migration is actual saved sample, read does not write");
            check(saved.goal.saved==200 && saved.skills.levels.get("ATTACK")==60 && saved.confirmations.contains("ds2.0") && saved.wishlist.contains(4587),"migration retains prior data");
            store.save(10,new AccountStore.Saved(saved.bank,saved.goal,saved.skills,saved.confirmations,saved.wishlist,saved.history.observe(bank(DAY,500))));
            AccountStore.Saved restored=store.load(10);
            check(restored.history.points.size()==2 && restored.history.points.get(1).total==500 && restored.goal.saved==200 && restored.wishlist.contains(4587),"schema 4 round trip");
        }
        check(store.load(11).history.points.isEmpty(),"history account isolation");
        String corrupt=files.get("a.properties").replace("history.count=2","history.count=91");
        files.put("a.properties",corrupt);
        try {store.load(10);throw new AssertionError("Oversized history accepted");}
        catch(IOException ok){check(files.get("a.properties").equals(corrupt),"invalid profile left untouched");}
        check(EconomyPanel.history(d,7).contains("One observed day"),"single observation label");
        check(EconomyPanel.overview(d,goal).contains("Cash after allocated savings"),"overview budgeting label");
        check(EconomyPanel.funding(d,goal,EquipmentAdvisor.Style.MELEE).contains("WISHLIST FUNDING"),"funding view");
        System.out.println("PASS: "+checks+" economy history, migration, funding and supplies checks");
    }
}
