package com.gielinoriq;

import java.util.*;
import net.runelite.api.*;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.gameval.VarbitID;
import net.runelite.api.gameval.VarPlayerID;
import net.runelite.client.game.ItemManager;

/** Game API adapter: must be called only on RuneLite's client thread. */
final class RuneLiteSnapshotReader {
    private final Client client;
    private final ItemManager items;
    RuneLiteSnapshotReader(Client client,ItemManager items) { this.client=client; this.items=items; }
    AccountData.Skills skills() {
        Map<String,Integer> levels=new LinkedHashMap<>(), xp=new LinkedHashMap<>();
        for(Skill skill:Skill.values()) {
            if(skill.name().equals("OVERALL")) continue;
            int level=client.getRealSkillLevel(skill), experience=client.getSkillExperience(skill);
            if(level<1 || level>126 || experience<0 || experience>200_000_000) return null;
            levels.put(skill.name(),level); xp.put(skill.name(),experience);
        }
        return levels.isEmpty()?null:new AccountData.Skills(System.currentTimeMillis(),levels,xp);
    }
    AccountData.Bank bank(ItemContainer container) {
        List<BankAssembler.Entry> entries=new ArrayList<>();
        for(Item item:container.getItems()) entries.add(new BankAssembler.Entry(item.getId(),item.getQuantity()));
        return BankAssembler.assemble(System.currentTimeMillis(),entries,
            id -> id==ItemID.BANK_FILLER || items.getItemComposition(id).getPlaceholderTemplateId()!=-1,
            items::canonicalize,
            id -> items.getItemComposition(id).getName(),
            id -> id==ItemID.COINS?1:id==ItemID.PLATINUM?1000:items.getItemPrice(id));
    }
    AccountData.Advisory advisory(AccountData.Advisory previous,boolean refreshPrices) {
        // Only own worn-item container and fixed catalog cached prices.
        ItemContainer worn=client.getItemContainer(net.runelite.api.gameval.InventoryID.WORN);
        Set<Integer> equipped=worn==null?null:new HashSet<>();
        String weapon=null;
        Map<GearPlanner.Slot,GearPlanner.Worn> gear=new EnumMap<>(GearPlanner.Slot.class);
        if(worn!=null) {
            Item[] slots=worn.getItems();
            for(Item item:slots) if(item!=null && item.getId()>0 && item.getQuantity()>0) equipped.add(items.canonicalize(item.getId()));
            for(GearPlanner.Slot slot:GearPlanner.Slot.values()) {
                int index=EquipmentInventorySlot.valueOf(slot.name()).getSlotIdx();
                if(index>=slots.length || slots[index]==null) continue;
                Item item=slots[index];
                gear.put(slot,item.getId()>0 && item.getQuantity()>0?
                    new GearPlanner.Worn(items.canonicalize(item.getId()),items.getItemComposition(item.getId()).getName()):
                    new GearPlanner.Worn(0,"Empty"));
            }
            GearPlanner.Worn main=gear.get(GearPlanner.Slot.WEAPON);
            if(main!=null) weapon=main.name;
        }
        Map<Integer,Long> prices=previous==null?Map.of():previous.prices;
        long updated=previous==null?0:previous.priceUpdated;
        if(refreshPrices || previous==null) {
            Map<Integer,Long> fetched=new HashMap<>();
            Set<Integer> priceIds=new HashSet<>(EconomyAdvisor.priceIds());
            priceIds.addAll(GearPlanner.priceIds());
            for(int id:priceIds) {
                long price=items.getItemPrice(id);
                if(price>0) fetched.put(id,price);
            }
            prices=fetched; updated=System.currentTimeMillis();
        }
        return new AccountData.Advisory(equipped,weapon,prices,updated,gear);
    }
    static List<QuestProgress.Entry> questCatalog() {
        List<QuestProgress.Entry> entries=new ArrayList<>();
        for(Quest quest:Quest.values()) entries.add(new QuestProgress.Entry(quest.name(),quest.getName()));
        return List.copyOf(entries);
    }
    QuestProgress.State questState(String name) {
        try {
            // Official journal query; no direct script calls, input or server actions.
            switch(Quest.valueOf(name).getState(client)) {
                case FINISHED: return QuestProgress.State.FINISHED;
                case NOT_STARTED: return QuestProgress.State.NOT_STARTED;
                case IN_PROGRESS: return QuestProgress.State.IN_PROGRESS;
                default: return QuestProgress.State.UNKNOWN;
            }
        } catch(RuntimeException ex) { return QuestProgress.State.UNKNOWN; }
    }
    private static final int[][] DIARY_BITS={
        {VarbitID.ARDOUGNE_DIARY_EASY_COMPLETE, VarbitID.ARDOUGNE_DIARY_MEDIUM_COMPLETE, VarbitID.ARDOUGNE_DIARY_HARD_COMPLETE, VarbitID.ARDOUGNE_DIARY_ELITE_COMPLETE},
        {VarbitID.DESERT_DIARY_EASY_COMPLETE, VarbitID.DESERT_DIARY_MEDIUM_COMPLETE, VarbitID.DESERT_DIARY_HARD_COMPLETE, VarbitID.DESERT_DIARY_ELITE_COMPLETE},
        {VarbitID.FALADOR_DIARY_EASY_COMPLETE, VarbitID.FALADOR_DIARY_MEDIUM_COMPLETE, VarbitID.FALADOR_DIARY_HARD_COMPLETE, VarbitID.FALADOR_DIARY_ELITE_COMPLETE},
        {VarbitID.FREMENNIK_DIARY_EASY_COMPLETE, VarbitID.FREMENNIK_DIARY_MEDIUM_COMPLETE, VarbitID.FREMENNIK_DIARY_HARD_COMPLETE, VarbitID.FREMENNIK_DIARY_ELITE_COMPLETE},
        {VarbitID.KANDARIN_DIARY_EASY_COMPLETE, VarbitID.KANDARIN_DIARY_MEDIUM_COMPLETE, VarbitID.KANDARIN_DIARY_HARD_COMPLETE, VarbitID.KANDARIN_DIARY_ELITE_COMPLETE},
        {VarbitID.ATJUN_EASY_DONE, VarbitID.ATJUN_MED_DONE, VarbitID.ATJUN_HARD_DONE, VarbitID.KARAMJA_DIARY_ELITE_COMPLETE},
        {VarbitID.KOUREND_DIARY_EASY_COMPLETE, VarbitID.KOUREND_DIARY_MEDIUM_COMPLETE, VarbitID.KOUREND_DIARY_HARD_COMPLETE, VarbitID.KOUREND_DIARY_ELITE_COMPLETE},
        {VarbitID.LUMBRIDGE_DIARY_EASY_COMPLETE, VarbitID.LUMBRIDGE_DIARY_MEDIUM_COMPLETE, VarbitID.LUMBRIDGE_DIARY_HARD_COMPLETE, VarbitID.LUMBRIDGE_DIARY_ELITE_COMPLETE},
        {VarbitID.MORYTANIA_DIARY_EASY_COMPLETE, VarbitID.MORYTANIA_DIARY_MEDIUM_COMPLETE, VarbitID.MORYTANIA_DIARY_HARD_COMPLETE, VarbitID.MORYTANIA_DIARY_ELITE_COMPLETE},
        {VarbitID.VARROCK_DIARY_EASY_COMPLETE, VarbitID.VARROCK_DIARY_MEDIUM_COMPLETE, VarbitID.VARROCK_DIARY_HARD_COMPLETE, VarbitID.VARROCK_DIARY_ELITE_COMPLETE},
        {VarbitID.WESTERN_DIARY_EASY_COMPLETE, VarbitID.WESTERN_DIARY_MEDIUM_COMPLETE, VarbitID.WESTERN_DIARY_HARD_COMPLETE, VarbitID.WESTERN_DIARY_ELITE_COMPLETE},
        {VarbitID.WILDERNESS_DIARY_EASY_COMPLETE, VarbitID.WILDERNESS_DIARY_MEDIUM_COMPLETE, VarbitID.WILDERNESS_DIARY_HARD_COMPLETE, VarbitID.WILDERNESS_DIARY_ELITE_COMPLETE}
    };
    private static final int[] COMBAT_BITS={VarbitID.CA_TOTAL_TASKS_COMPLETED_EASY,VarbitID.CA_TOTAL_TASKS_COMPLETED_MEDIUM,
        VarbitID.CA_TOTAL_TASKS_COMPLETED_HARD,VarbitID.CA_TOTAL_TASKS_COMPLETED_ELITE,VarbitID.CA_TOTAL_TASKS_COMPLETED_MASTER,VarbitID.CA_TOTAL_TASKS_COMPLETED_GRANDMASTER};
    boolean membersWorld() {
        Set<WorldType> types=client.getWorldType();
        return types!=null && types.contains(WorldType.MEMBERS);
    }
    AchievementProgress achievements() {
        if(!membersWorld()) return AchievementProgress.EMPTY;
        Map<String,Boolean> diaries=new LinkedHashMap<>();
        for(int r=0;r<DIARY_BITS.length;r++) for(int t=0;t<DIARY_BITS[r].length;t++) {
            Integer v=readBit(DIARY_BITS[r][t]);
            if(v!=null && (v==0 || v==1)) diaries.put(AchievementProgress.key(AchievementProgress.REGIONS.get(r),AchievementProgress.TIERS.get(t)),v==1);
        }
        Map<String,Integer> combat=new LinkedHashMap<>();
        for(int i=0;i<COMBAT_BITS.length;i++) {
            Integer v=readBit(COMBAT_BITS[i]);
            if(v!=null && v>=0) combat.put(AchievementProgress.COMBAT_TIERS.get(i),v);
        }
        Integer points=readBit(VarbitID.CA_POINTS);
        Integer count=null,max=null;
        try { count=client.getVarpValue(VarPlayerID.COLLECTION_COUNT); max=client.getVarpValue(VarPlayerID.COLLECTION_COUNT_MAX); }
        catch(RuntimeException ex) { count=null; max=null; }
        return new AchievementProgress(diaries,combat,points!=null&&points>=0?points:null,count,max);
    }
    private Integer readBit(int id) {
        try { return client.getVarbitValue(id); } catch(RuntimeException ex) { return null; }
    }
    boolean temporaryWorld() { return worldPauseReason()!=null; }
    String worldPauseReason() {
        // Fail closed on new or special world flags until their storage semantics are reviewed.
        Set<WorldType> types=client.getWorldType();
        if(types==null) return pauseReason(null);
        Set<String> names=new HashSet<>();
        for(WorldType type:types) names.add(type.name());
        return pauseReason(names);
    }
    static boolean normalWorld(Set<String> names) { return pauseReason(names)==null; }
    static String pauseReason(Set<String> names) {
        if(names==null) return "World type unavailable. Tracking paused.";
        Set<String> special=new TreeSet<>(names);
        special.removeAll(Set.of("MEMBERS","SKILL_TOTAL"));
        if(special.isEmpty()) return null;
        if(special.contains("LAST_MAN_STANDING")) return "LMS world: tracking paused. Switch to a regular world.";
        return "Tracking paused: "+String.join(", ",special).replace('_',' ').toLowerCase(Locale.ROOT)+". Switch to a regular world.";
    }
}
