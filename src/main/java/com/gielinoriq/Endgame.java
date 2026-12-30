package com.gielinoriq;

import java.util.*;

/** Static skill endgame planning; never infers achievement or collection completion. */
final class Endgame {
    private Endgame() {}
    static final class SkillGoal {
        final String skill;
        final int level, xpRemaining;
        SkillGoal(String skill,int level,int xpRemaining) { this.skill=skill; this.level=level; this.xpRemaining=xpRemaining; }
    }
    static List<SkillGoal> skills(AccountData data) {
        List<SkillGoal> goals=new ArrayList<>();
        data.levels.forEach((skill,level)->{
            if(level<99 && data.xp.containsKey(skill))
                goals.add(new SkillGoal(skill,level,Math.max(0,Progression.xpForLevel(99)-data.xp.get(skill))));
        });
        goals.sort(Comparator.comparingInt((SkillGoal s)->s.xpRemaining).thenComparing(s->s.skill));
        return List.copyOf(goals);
    }
}
