package com.gielinoriq;

import java.awt.BorderLayout;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import javax.swing.*;

/** Consolidated, passive personal plan within this plugin's own panel. */
final class FocusPanel extends JPanel {
    private static final long serialVersionUID=1L;
    enum Area {
        ALL("All priorities"), QUESTS("Quest readiness"), ENDGAME("Endgame"), SKILLS("Skill milestones"), GEAR("Weapon options"), RESOURCES("Resources"), SAVINGS("Savings");
        final String label;
        Area(String label){this.label=label;}
        @Override public String toString(){return label;}
    }
    private final JComboBox<Area> area=new JComboBox<>(Area.values());
    private final JButton settings=new JButton("Open gear planner");
    private final JEditorPane view=GielinorIqPanel.area();
    private final AdvisorPanel advice;
    private AccountData data;
    private Planner.Goal goal;
    private Set<String> confirmations=Set.of();
    private String last="";
    FocusPanel(AdvisorPanel advice,java.util.function.Consumer<Area> openTool) {
        super(new BorderLayout(0,4));this.advice=advice;
        JPanel controls=new JPanel(new java.awt.GridLayout(0,1,0,3));
        controls.add(new JLabel("Choose a priority area")); controls.add(area);controls.add(settings);add(controls,BorderLayout.NORTH);
        add(GielinorIqPanel.page(view),BorderLayout.CENTER);
        area.addActionListener(e->{updateActionLabel();render();});settings.addActionListener(e->openTool.accept((Area)area.getSelectedItem()));
        clear("Waiting for account data.");
    }
    private void updateActionLabel() {
        switch((Area)area.getSelectedItem()) {
            case QUESTS: case ENDGAME: settings.setText("Open quest planner"); break;
            case SKILLS: settings.setText("View skills"); break;
            case SAVINGS: settings.setText("Edit savings goal"); break;
            case RESOURCES: settings.setText("Open resource planner"); break;
            case GEAR: settings.setText("Open gear planner"); break;
            default: settings.setText("Gear & resource settings"); break;
        }
    }
    void clear(String message) {
        data=null;goal=null;confirmations=Set.of();area.setSelectedIndex(0);updateActionLabel();area.setEnabled(false);settings.setEnabled(false);
        last="";view.setText(GielinorIqPanel.html(GielinorIqPanel.esc(message)));
    }
    void update(AccountData data,Planner.Goal goal,Set<String> confirmations) {
        this.data=data;this.goal=goal;this.confirmations=Set.copyOf(confirmations);
        area.setEnabled(true);settings.setEnabled(true);render();
    }
    private static String sub(String s){return GielinorIqPanel.sub(s);}
    private static String esc(String s){return GielinorIqPanel.esc(s);}
    private static String section(String s){return GielinorIqPanel.section(s);}
    private static String card(String title,String detail) {
        return "<table width='100%' bgcolor='#24262a' cellpadding='5' cellspacing='0'><tr><td><b>"+esc(title)+"</b><br>"+sub(detail)+"</td></tr></table>";
    }
    private static String stamp(long time) {
        return DateTimeFormatter.ofPattern("MMM d HH:mm").withZone(ZoneId.systemDefault()).format(Instant.ofEpochMilli(time));
    }
    private boolean show(Area candidate){return area.getSelectedItem()==Area.ALL || area.getSelectedItem()==candidate;}
    private void render() {
        if(data==null) return;
        boolean members=advice.membersSelected(),self=advice.selfSelected();
        Long budget=advice.enteredBudget(); int batch=advice.batchSize();
        StringBuilder b=new StringBuilder(section("YOUR ACCOUNT PLAN"))
            .append("<p>").append(sub("Static planning, not live gameplay guidance. Settings from Gear & supplies: "+(members?"Members":"Membership not selected")+" · "+(self?"Self-sufficient":"Market estimates"))).append("</p>");
        if(show(Area.QUESTS)) {
            b.append(section("QUEST READINESS"));
            if(!members) b.append(sub("Curated quests are members-only. Open Gear & supplies to change membership planning."));
            else {
                int count=0;
                java.util.List<PersonalAdvisor.Quest> quests=PersonalAdvisor.quests(data,confirmations);
                if(quests.isEmpty()) b.append(sub(data.quests.catalog.isEmpty()?"Waiting for quest journal.":Progression.TARGETS.stream().allMatch(t->Progression.state(t,data.quests)==QuestProgress.State.FINISHED)?"All planner quests complete. See Endgame.":"No known unfinished planner quests; unknown states excluded."));
                for(PersonalAdvisor.Quest q:quests) {
                    if(area.getSelectedItem()==Area.ALL && count++>=2) break;
                    Progression.Report r=q.report;
                    String detail=r.met+"/"+r.requirements.size()+" skills met · "+r.confirmed+"/"+r.target.conditions.size()+" listed prerequisites met. "+
                        (q.xpRemaining==null?"XP gap unknown":Planner.gp(q.xpRemaining)+" XP remaining across listed skills")+".";
                    if(r.listedChecksMet()) detail+=" All listed checks met; verify actual eligibility.";
                    b.append(card(r.target.name,detail));
                }
                b.append("<p>").append(sub("Ranked by known total XP gap, not completion time; other prerequisites may apply. Choose Quests to review checklists.")).append("</p>");
            }
        }
        if(show(Area.ENDGAME) && (area.getSelectedItem()==Area.ENDGAME || Progression.TARGETS.stream().allMatch(t->Progression.state(t,data.quests)==QuestProgress.State.FINISHED))) b.append(GielinorIqPanel.endgame(data));
        if(show(Area.SKILLS)) {
            b.append(section("SKILL MILESTONES"));
            {
                java.util.List<PersonalAdvisor.Skill> skills=PersonalAdvisor.skills(data,members);
                if(!members) b.append("<p>").append(sub("Only listed free-to-play milestones shown.")).append("</p>");
                if(skills.isEmpty()) b.append(sub("No known upcoming listed milestones."));
                for(PersonalAdvisor.Skill s:skills.subList(0,Math.min(area.getSelectedItem()==Area.ALL?3:10,skills.size()))) {
                    Planner.Milestone m=s.milestone;
                    b.append(card(m.skill+" "+m.level+" → "+m.target,Planner.gp(s.xpRemaining)+" XP remaining · "+m.benefit));
                }
                b.append("<p>").append(sub("Sorted by XP remaining, not training time or importance; other requirements may apply.")).append("</p>");
            }
        }
        if(show(Area.GEAR)) {
            b.append(section("WEAPON OPTIONS"));
            b.append("<p>").append(sub("Style: "+advice.selectedStyle()+(self?" · Owned options only":budget==null?" · Invalid budget":" · Entered budget "+Planner.gp(budget)+" GP"))).append("</p>");
            java.util.List<EquipmentAdvisor.Result> options=PersonalAdvisor.equipment(data,advice.selectedStyle(),budget,members,self);
            if(options.isEmpty()) b.append(sub("No observed bank-owned or qualifying budget options in the starter catalog. Unknown ownership is excluded."));
            for(EquipmentAdvisor.Result r:options) {
                String detail=r.ownership==EquipmentAdvisor.Ownership.IN_BANK?"In last bank snapshot":"Not seen in bank/worn gear; within entered budget";
                if(!self && r.price!=null) detail+=" · Cached price "+Planner.gp(r.price)+" GP";
                if(!r.option.condition.isEmpty()) detail+=" · Check: "+r.option.condition;
                b.append(card(r.option.name,detail));
            }
            b.append("<p>").append(sub("Not ranked by combat effectiveness; no inventory check or equipment commands.")).append("</p>");
        }
        if(show(Area.RESOURCES)) {
            b.append(section("BANKED RESOURCE PLANS"));
            if(!members) b.append(sub("Starter recipes are members-only."));
            else for(PersonalAdvisor.Materials m:PersonalAdvisor.materials(data,batch,members)) {
                EconomyAdvisor.Estimate e=m.estimate;
                String detail=(m.possible==null?"Bank quantities unknown":Planner.gp(Math.min(batch,m.possible))+" / "+Planner.gp(batch)+" planned items supported by last-bank materials")+
                    (e.skillMet()?" · Listed skill met":" · "+e.recipe.skill+" "+(e.level==null?"?":e.level)+"/"+e.recipe.level);
                for(EconomyAdvisor.Need n:e.needs) detail+=" · "+n.material.name+": "+(n.missing()==null?"unknown":Planner.gp(n.missing())+" missing");
                if(!self && e.net!=null) detail+=" · Gross full-batch estimate "+Planner.gp(e.net)+" GP before tax";
                b.append(card(e.recipe.name,detail));
            }
            b.append("<p>").append(sub("Material quantities do not guarantee production eligibility. Check tools, other requirements and price movement in Gear & supplies.")).append("</p>");
        }
        if(show(Area.SAVINGS)) {
            b.append(section("SAVINGS TARGET"));
            if(self) b.append(sub("Market-based savings hidden in self-sufficient mode."));
            else if(goal==null) b.append(sub("No savings target saved. Open Savings goal to set one."));
            else b.append(card(goal.name,goal.percent()+"% allocated · "+Planner.gp(goal.remaining())+" GP remaining"+(Double.isNaN(goal.hours())?"":String.format(Locale.US," · %.1f hours at your entered rate",goal.hours()))));
        }
        b.append(section("DATA STATUS")).append("<p>").append(sub(data.bank==null?"Bank snapshot unavailable":"Last bank snapshot: "+stamp(data.bank.updated))).append("<br>")
            .append(sub(self?"Market estimates hidden":data.advisory.priceUpdated<=0?"Cached price sample unavailable":"Price cache sampled: "+stamp(data.advisory.priceUpdated)+" (underlying prices may be older)")).append("</p>");
        String html=GielinorIqPanel.html(b.toString());
        if(!html.equals(last)) {GielinorIqPanel.replaceContent(view,html);last=html;}
    }
}
