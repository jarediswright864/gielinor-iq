package com.gielinoriq;

import java.util.*;
import net.runelite.api.*;
import net.runelite.api.gameval.ItemID;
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
        if(worn!=null) {
            Item[] slots=worn.getItems();
            for(Item item:slots) if(item.getId()>0 && item.getQuantity()>0) equipped.add(items.canonicalize(item.getId()));
            int index=EquipmentInventorySlot.WEAPON.getSlotIdx();
            if(index<slots.length && slots[index].getId()>0) weapon=items.getItemComposition(slots[index].getId()).getName();
            if(weapon==null) weapon="None";
        }
        Map<Integer,Long> prices=previous==null?Map.of():previous.prices;
        long updated=previous==null?0:previous.priceUpdated;
        if(refreshPrices || previous==null) {
            Map<Integer,Long> fetched=new HashMap<>();
            for(int id:EconomyAdvisor.priceIds()) {
                long price=items.getItemPrice(id);
                if(price>0) fetched.put(id,price);
            }
            prices=fetched; updated=System.currentTimeMillis();
        }
        return new AccountData.Advisory(equipped,weapon,prices,updated);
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
