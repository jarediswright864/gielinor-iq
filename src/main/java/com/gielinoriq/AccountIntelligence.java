package com.gielinoriq;

import java.util.*;

/** A small explainable shortlist, not a universal account score or time estimate. */
final class AccountIntelligence {
    static final class Priority {
        final String title, reason;
        Priority(String title,String reason) { this.title=title; this.reason=reason; }
    }
    static List<Priority> priorities(AccountData data,boolean members) {
        List<Priority> list=new ArrayList<>();
        if(members) {
            for(PersonalAdvisor.Quest q:PersonalAdvisor.quests(data,data.confirmations)) {
                if(q.xpRemaining==null) continue;
                list.add(new Priority(q.report.target.name,q.report.listedChecksMet()?"Listed checks met; review quest journal.":Planner.gp(q.xpRemaining)+" XP across listed requirements; review Plan."));
                break;
            }
        }
        List<Endgame.SkillGoal> max=Endgame.skills(data);
        // On non-member worlds do not suggest member-only skills.
        Set<String> f2p=Set.of("ATTACK","STRENGTH","DEFENCE","HITPOINTS","RANGED","PRAYER","MAGIC","COOKING","WOODCUTTING","FISHING","FIREMAKING","CRAFTING","SMITHING","MINING","RUNECRAFTING");
        Endgame.SkillGoal close=max.stream().filter(s->s.level>=90 && (members||f2p.contains(s.skill))).findFirst().orElse(null);
        if(close!=null) list.add(new Priority(close.skill+" to 99",Planner.gp(close.xpRemaining)+" XP remaining; closest observed high-level skill by XP."));
        else {
            List<PersonalAdvisor.Skill> skills=PersonalAdvisor.skills(data,members);
            if(!skills.isEmpty()) {
                PersonalAdvisor.Skill s=skills.get(0);
                list.add(new Priority(s.milestone.skill+" to "+s.milestone.target,Planner.gp(s.xpRemaining)+" XP to listed milestone: "+s.milestone.benefit));
            }
        }
        if(members) {
            AchievementProgress a=data.achievements;
            String region=a.nextDiaryRegion();
            if(region!=null) list.add(new Priority(region+" "+a.nextDiaryTier(region)+" diary",a.completedIn(region)+"/4 tiers marked complete; review remaining in-game requirements."));
            if(a.totalCombatTasks()!=null) list.add(new Priority("Review combat achievements",a.totalCombatTasks()+" tasks reported complete; choose a remaining task in the journal."));
            if(a.collectionCount!=null && a.collectionCount<a.collectionMax) list.add(new Priority("Review collection log",a.collectionCount+" / "+a.collectionMax+" entries; choose a collection goal."));
        }
        return List.copyOf(list);
    }
}
