package com.gielinoriq;

import java.util.*;


public final class CoreCheck {
    private static int count;
    private static void check(boolean condition,String label) {
        if(!condition) throw new AssertionError(label);
        count++;
    }
    private static void invalid(Runnable call) {
        try { call.run(); throw new AssertionError("Expected invalid input rejection"); }
        catch(IllegalArgumentException | ArithmeticException expected) { count++; }
    }
    public static void main(String[] args) throws Exception {
        check(Planner.parseGp("2.4m")==2400000,"decimal suffix");
        check(Planner.parseGp("1,500")==1500,"comma");
        check(Planner.parseGp("1b")==1000000000,"billion");
        invalid(() -> Planner.parseGp("0.1"));
        invalid(() -> Planner.parseGp("1e999999999"));
        invalid(() -> Planner.parseGp("1,2,3"));
        invalid(() -> Planner.parseGp("1".repeat(49)));
        invalid(() -> Planner.parseGp("-1"));
        check(Planner.parseGp("9,223,372,036,854,775,807")==Long.MAX_VALUE,"bounded max GP");
        check(RuneLiteSnapshotReader.normalWorld(Set.of()) && RuneLiteSnapshotReader.normalWorld(Set.of("MEMBERS","SKILL_TOTAL")),"normal world allowlist");
        check(!RuneLiteSnapshotReader.normalWorld(Set.of("MEMBERS","SEASONAL")) &&
            !RuneLiteSnapshotReader.normalWorld(Set.of("FUTURE_UNKNOWN")) && !RuneLiteSnapshotReader.normalWorld(Set.of("PVP")) &&
            !RuneLiteSnapshotReader.normalWorld(null),"fail closed special and unknown world flags");
        Queue<Runnable> events=new ArrayDeque<>();
        LatestUiUpdate mailbox=new LatestUiUpdate(events::add);
        int[] seen={0};
        for(int i=1;i<=500;i++) {int number=i; mailbox.offer(()->seen[0]=number);}
        check(events.size()==1,"bounded pending UI work");
        events.remove().run();
        check(seen[0]==500 && events.isEmpty(),"latest UI snapshot only");
        mailbox.offer(()->seen[0]=501); mailbox.clear(); events.remove().run();
        check(seen[0]==500 && events.isEmpty(),"clear pending UI on disconnect");
        mailbox.offer(()->{seen[0]=502;mailbox.offer(()->seen[0]=503);});
        events.remove().run();events.remove().run();
        check(seen[0]==503 && events.isEmpty(),"UI update submitted during drain");
        invalid(() -> new Planner.Goal("bad",0,0,0));
        invalid(() -> new Planner.Goal("bad",100,-1,0));
        invalid(() -> Planner.parseGp("999999999999999999999b"));
        Planner.Goal goal=new Planner.Goal("Bow",100000000,25000000,2500000);
        check(goal.percent()==25 && goal.remaining()==75000000 && goal.hours()==30,"goal math");
        check(Double.isNaN(new Planner.Goal("Bow",100,1,0).hours()),"unknown rate");
        check(new Planner.Goal("Bow",100,120,0).hours()==0,"completed goal");
        check(Planner.safeMultiply(Long.MAX_VALUE,2)==Long.MAX_VALUE,"overflow multiply");
        check(Planner.safeAdd(Long.MAX_VALUE,2)==Long.MAX_VALUE,"overflow sum");
        List<Planner.Milestone> list=Planner.recommendations(Map.of("SLAYER",84,"PRAYER",43,"MAGIC",52));
        check(list.get(0).target==85 && list.get(0).skill.equals("SLAYER"),"nearest milestone");
        check(list.stream().noneMatch(m -> m.skill.equals("PRAYER")),"no achieved milestone");
        check(Planner.recommendations(Map.of()).isEmpty(),"empty levels");
        Progression.Target sote=Progression.TARGETS.get(0);
        Progression.Report partial=Progression.assess(sote,Map.of("AGILITY",70,"MINING",66));
        check(partial.met==1 && partial.unknown==6 && !partial.skillsMet(),"quest skills incomplete");
        check(partial.requirements.stream().anyMatch(r->r.skill.equals("MINING") && r.missingLevels()==4),"quest levels remaining");
        check(Progression.assess(sote,sote.levels).skillsMet(),"all known thresholds met");
        check(!Progression.assess(sote,Map.of()).skillsMet(),"unknown cannot pass");
        Progression.Target ds2=Progression.TARGETS.get(1);
        check(ds2.levels.size()==8 && ds2.levels.get("MAGIC")==75 && ds2.levels.get("HITPOINTS")==50,"DS2 thresholds");
        AccountData.Bank bank=new AccountData.Bank(500,List.of(
            new AccountData.Stack(995,"Coins",100,1),new AccountData.Stack(13204,"Platinum tokens",10,1000),
            new AccountData.Stack(42,"Example",5,20000),new AccountData.Stack(43,"Unpriced",1,0)));
        check(bank.total==110100 && bank.cash==10100 && bank.unpriced==1,"bank valuation");
        check(bank.items.get(0).id==42,"top stack");
        AccountData.Bank assembled=BankAssembler.assemble(500,List.of(
            new BankAssembler.Entry(-1,5),new BankAssembler.Entry(100,0),new BankAssembler.Entry(99,100),
            new BankAssembler.Entry(42,2),new BankAssembler.Entry(142,3),new BankAssembler.Entry(43,1)),
            id -> id==99,id -> id==142?42:id,id -> "Item "+id,id -> id==42?20000:-1);
        check(assembled.items.size()==2 && assembled.total==100000 && assembled.unpriced==1,"filter and combine bank inputs");
        check(assembled.items.get(0).quantity==5,"canonical quantity merge");
        AccountData.Skills skills=new AccountData.Skills(1000,Map.of("SLAYER",84,"MAGIC",52),Map.of("SLAYER",10000,"MAGIC",20000));
        AccountData data=new AccountData("Demo",skills,bank,Map.of("SLAYER",400));
        check(data.totalLevel()==136 && data.totalXp()==30000,"skill totals");
        check(Progression.assess(sote,Map.of("AGILITY",69)).requirements.stream().filter(r->r.skill.equals("AGILITY")).findFirst().get().missingXp()==null,"missing XP remains unknown");
        check(Progression.xpForLevel(70)==737627 && Progression.xpForLevel(99)==13034431,"XP table");
        Progression.Report xpGap=Progression.assess(sote,Map.of("AGILITY",69),Map.of("AGILITY",700000),Set.of("sote.0"));
        check(xpGap.requirements.stream().filter(r->r.skill.equals("AGILITY")).findFirst().get().missingXp()==37627,"XP gap");
        check(xpGap.confirmed==1 && !xpGap.listedChecksMet(),"manual prerequisite independent of levels");
        check(Progression.assess(sote,sote.levels,Map.of(),Set.of("sote.0","sote.1")).listedChecksMet(),"all listed checks only");
        check(Progression.validConfirmations(Set.of("sote.0","unknown")).equals(Set.of("sote.0")),"confirmation whitelist");
        check(Progression.TARGETS.size()==4,"quest catalog");
        AccountData.Bank testBank=new AccountData.Bank(500,List.of(new AccountData.Stack(1333,"Rune scimitar",1,15000),new AccountData.Stack(1515,"Yew logs",25,100),new AccountData.Stack(2357,"Gold bar",40,50),new AccountData.Stack(1603,"Ruby",1,500)));
        List<EquipmentAdvisor.Result> gear=EquipmentAdvisor.evaluate(EquipmentAdvisor.Style.MELEE,Map.of("ATTACK",65),Set.of(4587),testBank,Map.of(1333,15000L,4587,60000L,4151,2000000L),100000,true,false);
        check(gear.stream().anyMatch(r->r.option.id==4587 && r.ownership==EquipmentAdvisor.Ownership.EQUIPPED && !r.option.condition.isEmpty()),"equipped and quest warning");
        check(gear.stream().anyMatch(r->r.option.id==1333 && r.budgetStatus==EquipmentAdvisor.BudgetStatus.OWNED),"bank-owned option");
        check(gear.stream().anyMatch(r->r.option.id==4151 && !r.listedLevelsMet() && r.budgetStatus==EquipmentAdvisor.BudgetStatus.ABOVE_BUDGET),"level and budget gaps");
        check(EquipmentAdvisor.evaluate(EquipmentAdvisor.Style.MAGIC,Map.of(),null,null,Map.of(),0,false,false).stream().anyMatch(r->r.option.members && r.membershipBlocked && r.ownership==EquipmentAdvisor.Ownership.UNKNOWN && r.price==null),"unknown and membership");
        check(EquipmentAdvisor.evaluate(EquipmentAdvisor.Style.RANGED,Map.of("RANGED",70),Set.of(),testBank,Map.of(9185,1L),100,true,true).stream().allMatch(r->r.budgetStatus==EquipmentAdvisor.BudgetStatus.SELF_SUFFICIENT),"self sufficient hides purchase eligibility");
        invalid(()->EquipmentAdvisor.evaluate(EquipmentAdvisor.Style.RANGED,Map.of(),null,null,Map.of(),-1,true,false));
        EconomyAdvisor.Recipe yew=EconomyAdvisor.RECIPES.get(1), ruby=EconomyAdvisor.RECIPES.get(2);
        EconomyAdvisor.Estimate yewEstimate=EconomyAdvisor.estimate(yew,100,Map.of("FLETCHING",70),testBank,Map.of(1515,100L,66,150L),true);
        check(yewEstimate.skillMet() && yewEstimate.inputCost==10000 && yewEstimate.outputValue==15000 && yewEstimate.net==5000,"batch valuation");
        check(yewEstimate.needs.get(0).missing()==75,"materials shortfall");
        check(EconomyAdvisor.hourly(5000,30)==10000 && EconomyAdvisor.hourly(-5000,30)==-10000,"manual time estimate");
        check(EconomyAdvisor.hourly(Long.MAX_VALUE,1)==Long.MAX_VALUE,"hourly overflow");
        invalid(()->EconomyAdvisor.hourly(2,0));
        EconomyAdvisor.Estimate rubyEstimate=EconomyAdvisor.estimate(ruby,10,Map.of("CRAFTING",40),testBank,Map.of(2357,50L,1603,500L,11085,400L),false);
        check(!rubyEstimate.skillMet() && !rubyEstimate.members && rubyEstimate.net==-1500 && rubyEstimate.needs.get(1).missing()==9,"multi-input negative margin and skill gate");
        EconomyAdvisor.Estimate unknown=EconomyAdvisor.estimate(ruby,1,Map.of(),null,Map.of(2357,50L),true);
        check(unknown.net==null && unknown.inputCost==null && unknown.needs.get(0).missing()==null,"unknown price/quantity not zero");
        invalid(()->EconomyAdvisor.estimate(ruby,0,Map.of(),null,Map.of(),false));
        check(EconomyAdvisor.priceIds().containsAll(Set.of(1333,2357,1603,11085,66)),"fixed catalog prices");
        Map<String,Integer> allLevels=new HashMap<>(), allXp=new HashMap<>();
        for(Progression.Target t:Progression.TARGETS) for(String skill:t.levels.keySet()) allLevels.put(skill,70);
        allLevels.put("MAGIC",75);allLevels.put("PRAYER",42);allLevels.put("FLETCHING",70);
        allLevels.forEach((skill,level)->allXp.put(skill,Progression.xpForLevel(level)));
        AccountData full=new AccountData("Synthetic",new AccountData.Skills(1000,allLevels,allXp),testBank,Map.of(),Set.of("sote.0","sote.1"),
            new AccountData.Advisory(Set.of(4587),"Dragon scimitar",Map.of(1333,15000L,4151,2000000L),1000),new QuestProgress(RuneLiteSnapshotReader.questCatalog(),Map.of("SONG_OF_THE_ELVES",QuestProgress.State.NOT_STARTED,"DRAGON_SLAYER_II",QuestProgress.State.NOT_STARTED,"MONKEY_MADNESS_II",QuestProgress.State.NOT_STARTED,"SINS_OF_THE_FATHER",QuestProgress.State.NOT_STARTED)));
        List<PersonalAdvisor.Quest> questRanks=PersonalAdvisor.quests(full,full.confirmations);
        check(questRanks.size()==4 && questRanks.get(0).report.target.id.equals("sote") && questRanks.get(0).xpRemaining==0,"quest tie prefers confirmed prerequisites");
        check(PersonalAdvisor.quests(data,Set.of()).isEmpty(),"unknown target states not recommended");
        QuestProgress observed=new QuestProgress(RuneLiteSnapshotReader.questCatalog(),Map.of(
            "SONG_OF_THE_ELVES",QuestProgress.State.FINISHED,"MOURNINGS_END_PART_II",QuestProgress.State.FINISHED,
            "MAKING_HISTORY",QuestProgress.State.NOT_STARTED,"DRAGON_SLAYER_II",QuestProgress.State.IN_PROGRESS));
        check(Progression.state(sote,observed)==QuestProgress.State.FINISHED,"target completion read");
        check(Progression.met(sote.conditions.get(0),observed,Set.of()),"automatic prerequisite");
        check(!Progression.met(sote.conditions.get(1),observed,Set.of("sote.1")),"observed state overrides stale manual confirmation");
        check(Progression.met(sote.conditions.get(1),QuestProgress.EMPTY,Set.of("sote.1")),"manual fallback retained");
        check(!observed.allFinished() && observed.count(QuestProgress.State.UNKNOWN)>0,"unknown not complete");
        AccountData finished=new AccountData("Synthetic",new AccountData.Skills(1000,allLevels,allXp),testBank,Map.of(),Set.of(),full.advisory,observed);
        check(PersonalAdvisor.quests(finished,Set.of()).size()==1 && PersonalAdvisor.quests(finished,Set.of()).get(0).report.target.id.equals("ds2"),"finished and unknown targets excluded");
        Map<String,Boolean> diary=new HashMap<>();
        for(String t:AchievementProgress.TIERS) { diary.put(AchievementProgress.key("Ardougne",t),!t.equals("Elite")); diary.put(AchievementProgress.key("Falador",t),true); }
        AchievementProgress a=new AchievementProgress(diary,Map.of("Easy",10),30,100,1500);
        check(a.completedDiaries()==7 && a.nextDiaryRegion().equals("Ardougne") && a.nextDiaryTier("Ardougne").equals("Elite"),"diary known tier priority");
        check(a.totalCombatTasks()==null,"partial combat count unknown");
        int[] journalReads={0}; boolean[] memberWorld={true};
        net.runelite.api.Client simulated=(net.runelite.api.Client)java.lang.reflect.Proxy.newProxyInstance(
            net.runelite.api.Client.class.getClassLoader(),new Class<?>[]{net.runelite.api.Client.class},(proxy,method,args2)->{
                switch(method.getName()) {
                    case "getWorldType": return memberWorld[0]?EnumSet.of(net.runelite.api.WorldType.MEMBERS):EnumSet.noneOf(net.runelite.api.WorldType.class);
                    case "getVarbitValue":
                        journalReads[0]++;
                        int id=(Integer)args2[0];
                        if(id==net.runelite.api.gameval.VarbitID.ARDOUGNE_DIARY_EASY_COMPLETE || id==net.runelite.api.gameval.VarbitID.ATJUN_EASY_DONE) return 1;
                        if(id==net.runelite.api.gameval.VarbitID.FALADOR_DIARY_MEDIUM_COMPLETE) throw new IllegalStateException("unavailable");
                        return 0;
                    case "getVarpValue": journalReads[0]++; return (Integer)args2[0]==net.runelite.api.gameval.VarPlayerID.COLLECTION_COUNT_MAX?1500:100;
                    default: throw new AssertionError("Unexpected client call "+method.getName());
                }
            });
        RuneLiteSnapshotReader adapter=new RuneLiteSnapshotReader(simulated,null);
        AchievementProgress sampled=adapter.achievements();
        check(sampled.diaries.size()==47 && sampled.completedDiaries()==2 && sampled.collectionCount==100 && sampled.totalCombatTasks()==0 && journalReads[0]==57,"fixed journal reads, legacy Karamja, unknown exceptions");
        memberWorld[0]=false;
        check(adapter.achievements()==AchievementProgress.EMPTY && journalReads[0]==57,"no journal reads outside members worlds");
        check(new AchievementProgress(Map.of(),Map.of(),null,100,0).collectionCount==null,"invalid collection maximum unknown");
        check(AchievementProgress.EMPTY.nextDiaryRegion()==null && AchievementProgress.EMPTY.collectionCount==null,"no false priorities for unknown values");
        AccountData dashboard=new AccountData("Synthetic",new AccountData.Skills(1000,allLevels,allXp),testBank,Map.of(),Set.of(),finished.advisory,observed,a,true);
        check(AccountIntelligence.priorities(dashboard,true).stream().anyMatch(p->p.title.contains("Ardougne Elite")),"dashboard diary priority");
        check(AccountIntelligence.priorities(dashboard,false).stream().noneMatch(p->p.title.contains("diary")||p.title.contains("collection")||p.title.contains("Dragon Slayer")),"nonmember priority gate");
        check(!Endgame.skills(finished).isEmpty() && Endgame.skills(finished).get(0).xpRemaining>0,"endgame XP remaining");
        check(RuneLiteSnapshotReader.pauseReason(Set.of("MEMBERS","LAST_MAN_STANDING")).contains("LMS"),"LMS reason");
        List<QuestProgress.Entry> catalog=RuneLiteSnapshotReader.questCatalog().subList(0,17);
        QuestProgress.Scanner scanner=new QuestProgress.Scanner(catalog);
        int[] calls={0};
        java.util.function.Function<String,QuestProgress.State> read=k->{calls[0]++;return QuestProgress.State.FINISHED;};
        for(int i=0;i<3;i++) check(scanner.tick(read)==QuestProgress.EMPTY && calls[0]==0,"settle before quest read");
        check(scanner.tick(read)==QuestProgress.EMPTY && calls[0]==8,"bounded scan");
        check(scanner.tick(read)==QuestProgress.EMPTY && calls[0]==16,"no partial snapshot");
        check(scanner.tick(read).allFinished() && calls[0]==17,"publish complete pass");
        check(scanner.tick(read).allFinished() && calls[0]==17,"throttled refresh");
        scanner.reset();
        check(scanner.tick(read)==QuestProgress.EMPTY && calls[0]==17,"new account cannot see previous quest state");
        check(RuneLiteSnapshotReader.questCatalog().stream().anyMatch(e->e.key.equals("RECIPE_FOR_DISASTER__KING_AWOWOGEI")),"official prerequisite entry present");
        List<PersonalAdvisor.Skill> skillRanks=PersonalAdvisor.skills(full,true);
        check(!skillRanks.isEmpty() && skillRanks.stream().map(s->s.milestone.skill).distinct().count()==skillRanks.size(),"unique upcoming skills");
        check(PersonalAdvisor.skills(full,false).stream().allMatch(s->s.milestone.skill.equals("PRAYER")||s.milestone.skill.equals("MAGIC")),"F2P milestone gate");
        check(PersonalAdvisor.skills(full,true).stream().filter(s->s.milestone.skill.equals("PRAYER")).findFirst().get().xpRemaining==Progression.xpForLevel(43)-Progression.xpForLevel(42),"exact skill XP gap");
        List<EquipmentAdvisor.Result> shortlist=PersonalAdvisor.equipment(full,EquipmentAdvisor.Style.MELEE,3000000L,true,false);
        check(shortlist.size()==2 && shortlist.get(0).option.id==1333 && shortlist.get(1).option.id==4151,"owned then budget options; equipped omitted");
        check(PersonalAdvisor.equipment(full,EquipmentAdvisor.Style.MELEE,3000000L,true,true).size()==1,"self mode owned only");
        check(PersonalAdvisor.equipment(full,EquipmentAdvisor.Style.MELEE,null,true,false).size()==1,"invalid budget excludes acquisition");
        check(PersonalAdvisor.equipment(full,EquipmentAdvisor.Style.MELEE,3000000L,false,false).size()==1,"membership excluded");
        AccountData noBank=new AccountData("Unknown",new AccountData.Skills(1000,allLevels,allXp),null,Map.of(),Set.of(),new AccountData.Advisory(Set.of(),null,Map.of(4151,1L),1000));
        check(PersonalAdvisor.equipment(noBank,EquipmentAdvisor.Style.MELEE,3000000L,true,false).isEmpty(),"unknown ownership not promoted");
        check(PersonalAdvisor.materials(noBank,100,true).stream().allMatch(m->m.possible==null),"unknown bank capacity");
        List<PersonalAdvisor.Materials> plans=PersonalAdvisor.materials(full,100,true);
        check(plans.get(0).estimate.recipe==yew && plans.get(0).possible==25,"rank known bank material coverage");
        check(plans.stream().filter(m->m.estimate.recipe==ruby).findFirst().get().possible==1,"limiting material capacity");
        check(PersonalAdvisor.materials(full,100,false).stream().noneMatch(m->m.estimate.members),"members-only recipes gated");
        check(GearPlanner.ENTRIES.stream().map(e->e.id).distinct().count()==GearPlanner.ENTRIES.size(),"unique curated item ids");
        check(GearPlanner.ENTRIES.stream().filter(e->e.quest!=null).allMatch(e->RuneLiteSnapshotReader.questCatalog().stream().anyMatch(q->q.key.equals(e.quest))),"gear quest keys are official journal entries");
        AccountData gearData=new AccountData("Synthetic gear",new AccountData.Skills(1000,Map.of("ATTACK",82,"DEFENCE",65),Map.of("ATTACK",0,"DEFENCE",0)),new AccountData.Bank(1000,List.of(new AccountData.Stack(1127,"Rune platebody",1,1))),Map.of(),Set.of(),new AccountData.Advisory(Set.of(4587),"Dragon scimitar",Map.of(11832,5000L,26219,10000L),1000,Map.of(GearPlanner.Slot.WEAPON,new GearPlanner.Worn(4587,"Dragon scimitar"))),new QuestProgress(List.of(),Map.of("MONKEY_MADNESS_I",QuestProgress.State.FINISHED)),AchievementProgress.EMPTY,true,Set.of(4587));
        List<GearPlanner.Result> body=GearPlanner.evaluate(gearData,EquipmentAdvisor.Style.MELEE,GearPlanner.Slot.BODY,1000,true,false,false);
        GearPlanner.Result rune=body.stream().filter(r->r.entry.id==1127).findFirst().orElseThrow();
        check(rune.ownership==EquipmentAdvisor.Ownership.IN_BANK && !rune.checksMet() && rune.quest==QuestProgress.State.UNKNOWN,"unknown quest not completed even if owned");
        check(GearPlanner.evaluate(gearData,EquipmentAdvisor.Style.MELEE,GearPlanner.Slot.BODY,1000,true,false,true).stream().allMatch(r->r.budget==EquipmentAdvisor.BudgetStatus.OWNED||r.budget==EquipmentAdvisor.BudgetStatus.WITHIN_BUDGET),"budget filter");
        check(GearPlanner.evaluate(gearData,EquipmentAdvisor.Style.MELEE,GearPlanner.Slot.BODY,1000,true,true,true).size()==body.size(),"self mode ignores market filter");
        check(GearPlanner.evaluate(gearData,EquipmentAdvisor.Style.MELEE,GearPlanner.Slot.WEAPON,1000,true,true,false).stream().allMatch(r->r.price==null),"self mode suppresses prices");
        GearPlanner.Result scim=GearPlanner.evaluate(gearData,EquipmentAdvisor.Style.MELEE,GearPlanner.Slot.WEAPON,1000,true,false,false).stream().filter(r->r.entry.id==4587).findFirst().orElseThrow();
        check(scim.checksMet() && scim.ownership==EquipmentAdvisor.Ownership.EQUIPPED,"completed quest and worn weapon");
        check(gearData.advisory.slots.get(GearPlanner.Slot.WEAPON).id==4587 && !gearData.advisory.slots.containsKey(GearPlanner.Slot.BODY),"worn slot unknown not conflated with empty");
        check(GearPlanner.evaluate(noBank,EquipmentAdvisor.Style.MELEE,GearPlanner.Slot.WEAPON,1000,true,false,false).stream().allMatch(r->r.ownership==EquipmentAdvisor.Ownership.UNKNOWN),"no bank is unknown");
        check(!GearPlanner.priceIds().contains(10551),"untradeable torso has no market quote");
        check(GearPlanner.evaluate(gearData,EquipmentAdvisor.Style.MELEE,GearPlanner.Slot.BODY,1000,false,false,false).stream().filter(r->r.entry.id==11832).allMatch(r->r.membersBlocked),"membership gate");
        Map<String,String> files=new java.util.concurrent.ConcurrentHashMap<>();
        AccountStore store=new AccountStore(new AccountStore.Storage() {
            public String read(String filename) { return files.get(filename); }
            public void write(String filename,String contents) { files.put(filename,contents); }
        });
        {
            check(store.load(5).bank==null,"first use");
            store.save(5,new AccountStore.Saved(bank,goal,skills));
            AccountStore.Saved loaded=store.load(5);
            check(loaded.bank.total==bank.total && loaded.goal.hours()==30,"round trip");
            check(loaded.skills.sameValues(skills) && loaded.skills.updated==1000,"skill persistence");
            store.save(9,new AccountStore.Saved(bank,goal,skills,Set.of("ds2.0","unrecognized"),Set.of(4587,10551,-1)));
            check(store.load(9).confirmations.equals(Set.of("ds2.0")) && store.load(5).confirmations.isEmpty(),"checklist persistence and isolation");
            check(store.load(9).wishlist.equals(Set.of(4587,10551)) && store.load(5).wishlist.isEmpty(),"wishlist round-trip and account isolation");
            files.put("a.properties","schema=2\ngoal.name=Old\ngoal.target=100\ngoal.saved=5\ngoal.rate=1");
            check(store.load(10).goal.name.equals("Old") && store.load(10).confirmations.isEmpty(),"v2 profile migration");
            check(data.sessionXp==400,"session gain");
            java.util.concurrent.ExecutorService worker=java.util.concurrent.Executors.newFixedThreadPool(2);
            try {
                ProfileRepository repo=new ProfileRepository(store,worker);
                repo.save(7,new AccountStore.Saved(bank,goal,skills));
                repo.save(7,new AccountStore.Saved(bank,new Planner.Goal("Updated",100,25,1),skills));
                check(repo.load(7).get(5,java.util.concurrent.TimeUnit.SECONDS).goal.name.equals("Updated"),"ordered asynchronous saves");
                check(repo.load(8).get(5,java.util.concurrent.TimeUnit.SECONDS).skills==null,"async account isolation");
            } finally { worker.shutdownNow(); }
            check(store.load(6).goal==null && store.load(6).skills==null,"account isolation");
            store.save(6,new AccountStore.Saved(null,new Planner.Goal("Other",10,0,0),null));
            check(store.load(5).goal.name.equals("Bow"),"no cross-account writes");
            store.save(5,new AccountStore.Saved(new AccountData.Bank(123,List.of()),null,null));
            check(store.load(5).bank.items.isEmpty() && store.load(5).goal==null,"empty bank");
            files.put("5.properties","schema=3\nbank.count=2\nbank.time=123\nbank.0.id=995\nbank.0.qty=1\nbank.0.price=1\nbank.0.name=Coins\nbank.1.id=995\nbank.1.qty=1\nbank.1.price=1\nbank.1.name=Coins");
            try { store.load(5); throw new AssertionError("Duplicate item ID accepted"); }
            catch(java.io.IOException expected) { count++; }
            files.put("5.properties","schema=3\nbank.count=1\nbank.0.id=995\nbank.0.qty=1\nbank.0.price=1\nbank.0.name=Coins");
            try { store.load(5); throw new AssertionError("Bank with no timestamp accepted"); }
            catch(java.io.IOException expected) { count++; }
            files.put("5.properties","schema=99");
            try { store.load(5); throw new AssertionError("Unsupported schema accepted"); }
            catch(java.io.IOException expected) { count++; }
            files.put("5.properties","x".repeat(AccountStore.MAX_PROFILE_CHARS+1));
            try { store.load(5); throw new AssertionError("Oversized profile accepted"); }
            catch(java.io.IOException expected) { count++; }
        }
        System.out.println("PASS: "+count+" core checks");
    }
}
