package com.gielinoriq;

import java.util.*;

/** Explainable, local calculations over existing snapshots; no game actions or new client reads. */
final class PersonalAdvisor {
    private PersonalAdvisor() {}
    static final class Quest {
        final Progression.Report report;
        final Long xpRemaining;
        final long levelsRemaining;
        Quest(Progression.Report report) {
            this.report=report;
            long xp=0, levels=0; boolean known=report.unknown==0;
            for(Progression.Requirement r:report.requirements) {
                levels+=r.missingLevels();
                Integer missing=r.missingXp();
                if(missing==null) known=false; else xp+=missing;
            }
            this.xpRemaining=known?xp:null; this.levelsRemaining=levels;
        }
    }
    static final class Skill {
        final Planner.Milestone milestone;
        final long xpRemaining;
        Skill(Planner.Milestone milestone,long xpRemaining) {
            this.milestone=milestone;this.xpRemaining=xpRemaining;
        }
    }
    static final class Materials {
        final EconomyAdvisor.Estimate estimate;
        final Long possible;
        Materials(EconomyAdvisor.Estimate estimate) {
            this.estimate=estimate;
            Long capacity=null; boolean unknown=false;
            for(EconomyAdvisor.Need need:estimate.needs) {
                if(need.inBank==null) { unknown=true; break; }
                long n=need.inBank/need.material.quantity;
                capacity=capacity==null?n:Math.min(capacity,n);
            }
            possible=unknown?null:capacity;
        }
    }
    static List<Quest> quests(AccountData data,Set<String> confirmations) {
        List<Quest> list=new ArrayList<>();
        for(Progression.Target target:Progression.TARGETS) {
            QuestProgress.State state=Progression.state(target,data.quests);
            if(state==QuestProgress.State.NOT_STARTED || state==QuestProgress.State.IN_PROGRESS)
                list.add(new Quest(Progression.assess(target,data.levels,data.xp,confirmations,data.quests)));
        }
        // Rank known totals by XP gap, not by time or guaranteed quest eligibility.
        list.sort(Comparator.comparing((Quest q)->q.xpRemaining==null)
            .thenComparingLong(q->q.xpRemaining==null?Long.MAX_VALUE:q.xpRemaining)
            .thenComparingLong(q->q.report.target.conditions.size()-q.report.confirmed)
            .thenComparing(q->q.report.target.name));
        return List.copyOf(list);
    }
    static List<Skill> skills(AccountData data,boolean members) {
        List<Skill> list=new ArrayList<>();
        for(Planner.Milestone m:Planner.recommendations(data.levels)) {
            if(!members && !(m.skill.equals("PRAYER") || m.skill.equals("MAGIC"))) continue;
            Integer xp=data.xp.get(m.skill);
            if(xp!=null && xp>=0) list.add(new Skill(m,Math.max(0,Progression.xpForLevel(m.target)-xp)));
        }
        list.sort(Comparator.comparingLong((Skill s)->s.xpRemaining)
            .thenComparing(s->s.milestone.skill).thenComparingInt(s->s.milestone.target));
        // Show one upcoming milestone per skill so a single skill cannot dominate.
        Set<String> seen=new HashSet<>();
        list.removeIf(s->!seen.add(s.milestone.skill));
        return List.copyOf(list);
    }
    static List<EquipmentAdvisor.Result> equipment(AccountData data,EquipmentAdvisor.Style style,Long budget,boolean members,boolean self) {
        List<EquipmentAdvisor.Result> candidates=new ArrayList<>();
        for(EquipmentAdvisor.Result r:EquipmentAdvisor.evaluate(style,data.levels,data.advisory.equipped,data.bank,
            data.advisory.prices,budget==null?0:budget,members,self)) {
            if(r.membershipBlocked || !r.listedLevelsMet() || r.ownership==EquipmentAdvisor.Ownership.EQUIPPED) continue;
            // Unknown ownership is never labelled as an acquisition opportunity.
            if(r.ownership==EquipmentAdvisor.Ownership.IN_BANK ||
                (!self && budget!=null && r.ownership==EquipmentAdvisor.Ownership.NOT_SEEN &&
                    r.budgetStatus==EquipmentAdvisor.BudgetStatus.WITHIN_BUDGET)) candidates.add(r);
        }
        return List.copyOf(candidates);
    }
    static List<Materials> materials(AccountData data,int batch,boolean members) {
        List<Materials> list=new ArrayList<>();
        for(EconomyAdvisor.Recipe r:EconomyAdvisor.RECIPES)
            list.add(new Materials(EconomyAdvisor.estimate(r,batch,data.levels,data.bank,data.advisory.prices,members)));
        list.sort(Comparator.comparing((Materials m)->!m.estimate.members || !m.estimate.skillMet())
            .thenComparing(m->m.possible==null)
            .thenComparing(Comparator.comparingLong((Materials m)->m.possible==null?-1:Math.min(batch,m.possible)).reversed())
            .thenComparing(m->m.estimate.recipe.name));
        return List.copyOf(list);
    }
}
