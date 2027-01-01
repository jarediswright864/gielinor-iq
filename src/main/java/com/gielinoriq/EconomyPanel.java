package com.gielinoriq;

import java.awt.BorderLayout;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.*;
import javax.swing.*;

/** Local sidebar estimates using only immutable snapshots and the existing manual mode preference. */
final class EconomyPanel extends JPanel {
    private static final long serialVersionUID=1L;
    private static final DateTimeFormatter DAY=DateTimeFormatter.ofPattern("MMM d, yyyy",Locale.US).withZone(ZoneOffset.UTC);
    private static final DateTimeFormatter TIME=DateTimeFormatter.ofPattern("MMM d, HH:mm 'UTC'",Locale.US).withZone(ZoneOffset.UTC);
    private final ToolTabs pages=new ToolTabs();
    private final JEditorPane overview=GielinorIqPanel.area(), historyView=GielinorIqPanel.area(), gearView=GielinorIqPanel.area();
    private final JButton savings=new JButton("Set / edit savings goal"), bankLink=new JButton("View saved bank"),
        wishlist=new JButton("Edit wishlist"), resources=new JButton("Plan skilling supplies"), settings=new JButton("Planning settings");
    private final JComboBox<Integer> range=new JComboBox<>(new Integer[]{7,30,90});
    private final JComboBox<EquipmentAdvisor.Style> style=new JComboBox<>(EquipmentAdvisor.Style.values());
    private AccountData data;
    private Planner.Goal goal;
    private boolean self;
    private String lastOverview="",lastHistory="",lastGear="";
    EconomyPanel() {
        super(new BorderLayout());
        JPanel summary=new JPanel(new BorderLayout(0,4));
        JPanel summaryActions=new JPanel(new BorderLayout(0,3));
        JPanel basicActions=new JPanel(new java.awt.GridLayout(0,1,0,3));
        basicActions.add(savings); basicActions.add(resources);
        summaryActions.add(basicActions,BorderLayout.CENTER); summaryActions.add(settings,BorderLayout.SOUTH);
        summary.add(summaryActions,BorderLayout.NORTH);
        summary.add(GielinorIqPanel.page(overview),BorderLayout.CENTER);
        pages.addTab("Overview",summary);
        JPanel history=new JPanel(new BorderLayout(0,4));
        JPanel historyControls=new JPanel(new BorderLayout());
        historyControls.add(new JLabel("Observed days"),BorderLayout.WEST); historyControls.add(range,BorderLayout.EAST);
        JPanel historyActions=new JPanel(new java.awt.GridLayout(0,1,0,3));
        historyActions.add(historyControls); historyActions.add(bankLink);
        history.add(historyActions,BorderLayout.NORTH); history.add(GielinorIqPanel.page(historyView),BorderLayout.CENTER);
        pages.addTab("History",history);
        JPanel gear=new JPanel(new BorderLayout(0,4));
        JPanel fundingActions=new JPanel(new java.awt.GridLayout(0,1,0,3));
        fundingActions.add(wishlist); fundingActions.add(new JLabel("Combat style")); fundingActions.add(style);
        gear.add(fundingActions,BorderLayout.NORTH); gear.add(GielinorIqPanel.page(gearView),BorderLayout.CENTER);
        pages.addTab("Funding",gear);
        add(pages,BorderLayout.CENTER);
        pages.addChangeListener(e->render());
        range.addActionListener(e->render()); style.addActionListener(e->render());
        clear("Waiting for account data.");
    }
    void setNavigation(Runnable openSavings,Runnable openWishlist,Runnable openBank,Runnable openResources,Runnable openSettings) {
        savings.addActionListener(e->openSavings.run()); wishlist.addActionListener(e->openWishlist.run());
        bankLink.addActionListener(e->openBank.run()); resources.addActionListener(e->openResources.run());
        settings.addActionListener(e->openSettings.run());
    }
    void openOverview() { pages.setSelectedIndex(0); }
    void openFunding() { pages.setSelectedIndex(2); }
    private void setActions(boolean active) {
        savings.setEnabled(active && !self); bankLink.setEnabled(active && !self);
        wishlist.setEnabled(active); resources.setEnabled(active); settings.setEnabled(active); settings.setVisible(active && self);
    }
    void clear(String message) {
        data=null; goal=null; self=false;
        range.setSelectedIndex(0); style.setSelectedIndex(0);
        range.setEnabled(false); style.setEnabled(false); setActions(false);
        String content=GielinorIqPanel.html(GielinorIqPanel.esc(message));
        overview.setText(content); historyView.setText(content); gearView.setText(content);
        lastOverview=lastHistory=lastGear="";
    }
    void update(AccountData snapshot,Planner.Goal active,boolean selfSufficient) {
        data=snapshot; goal=active; self=selfSufficient;
        range.setEnabled(!self); style.setEnabled(!self); setActions(true);
        render();
    }
    private static String metric(String a,String b){return GielinorIqPanel.metric(a,b);}
    private static String section(String s){return GielinorIqPanel.section(s);}
    private static String sub(String s){return "<p>"+GielinorIqPanel.sub(s)+"</p>";}
    private static String gp(Long n){return n==null?"Unavailable":Planner.gp(n)+" GP";}
    private static String esc(String s){return GielinorIqPanel.esc(s);}
    private static String time(long t){return TIME.format(Instant.ofEpochMilli(t));}
    private void render() {
        if(data==null) return;
        if(self) {
            String hidden=GielinorIqPanel.html(section("SELF-SUFFICIENT MODE")+sub("Market estimates, history and gear funding are hidden in this mode. Open Planning settings to change it, or Plan skilling supplies for quantities."));
            lastOverview=replace(overview,lastOverview,hidden);
            lastHistory=replace(historyView,lastHistory,hidden);
            lastGear=replace(gearView,lastGear,hidden);
            return;
        }
        // Render only the active view; account replacement/clear resets all hidden panes.
        switch(pages.getSelectedIndex()) {
            case 0: lastOverview=replace(overview,lastOverview,GielinorIqPanel.html(overview(data,goal))); break;
            case 1: lastHistory=replace(historyView,lastHistory,GielinorIqPanel.html(history(data,(Integer)range.getSelectedItem()))); break;
            case 2: lastGear=replace(gearView,lastGear,GielinorIqPanel.html(funding(data,goal,(EquipmentAdvisor.Style)style.getSelectedItem()))); break;
            default: break;
        }
    }
    private static String replace(JEditorPane pane,String old,String value) {
        if(!value.equals(old)) GielinorIqPanel.replaceContent(pane,value);
        return value;
    }
    static String overview(AccountData d,Planner.Goal goal) {
        Long available=EconomyIntelligence.availableCash(d.bank,goal);
        StringBuilder b=new StringBuilder(section("YOUR MONEY PLAN"))
            .append(sub("Open your bank in-game, set a savings goal, then use Funding to plan equipment."));
        if(d.bank==null) b.append(sub("Open the main bank to capture your first estimate."));
        else b.append(metric("Last estimated bank value",gp(d.bank.total)))
            .append(metric("Bank coins + tokens",gp(d.bank.cash)))
            .append(sub("Snapshot: "+time(d.bank.updated)+" · "+d.bank.unpriced+" unpriced item stacks."))
            .append(metric("Cash after allocated savings",gp(available)))
            .append(sub("Conservatively subtracts your manually allocated goal savings from last-observed bank cash. Does not reserve or move GP."));
        b.append(section("SAVINGS GOAL"));
        if(goal==null) b.append(sub("No goal saved. Use Set / edit savings goal above."));
        else b.append("<p><b>").append(esc(goal.name)).append("</b></p>")
            .append(metric("Progress",goal.percent()+"%"))
            .append(sub(gp(goal.saved)+" allocated / "+gp(goal.target)+" target"))
            .append(metric("Remaining",gp(goal.remaining())))
            .append(sub(Double.isNaN(goal.hours())?"Enter an estimated GP/hour in Savings goal to estimate time.":String.format(Locale.US,"%.1f hours at your own estimated rate.",goal.hours())));
        b.append(section("PRICE SOURCE")).append(sub("Uses RuneLite's cached item prices. Bank totals exclude unpriced items and other storage; not liquidation or real-time GE quotes."));
        return b.toString();
    }
    static String history(AccountData d,int observedDays) {
        List<BankHistory.Point> points=d.history.recent(observedDays);
        StringBuilder b=new StringBuilder(section("BANK VALUE HISTORY"));
        if(points.isEmpty()) return b.append(sub("No observations. Open your main bank normally to start tracking.")).toString();
        BankHistory.Point first=points.get(0),last=points.get(points.size()-1);
        b.append(metric("Latest observed estimate",gp(last.total)));
        if(points.size()>1) {
            long delta=last.total-first.total;
            b.append(metric("Change across selected observations",(delta>0?"+":"")+gp(delta)))
                .append(sub(DAY.format(Instant.ofEpochMilli(first.time))+" to "+DAY.format(Instant.ofEpochMilli(last.time))));
        } else b.append(sub("One observed day so far. No change estimate yet."));
        b.append(sub("One latest captured sample per UTC day. Up to 90 observed days; missing dates are not filled in."));
        for(int i=points.size()-1;i>=0;i--) {
            BankHistory.Point p=points.get(i);
            b.append("<table width='100%' bgcolor='#24262a' cellpadding='5' cellspacing='0'><tr><td><b>")
                .append(DAY.format(Instant.ofEpochMilli(p.time))).append("</b><br>").append(esc(gp(p.total)))
                .append("<br>").append(GielinorIqPanel.sub(gp(p.cash)+" cash · "+p.unpriced+" unpriced")).append("</td></tr></table>");
        }
        return b.append(sub("Changes reflect bank contents and cached valuation changes, not earned profit. Unpriced items and stale prices may affect comparisons.")).toString();
    }
    static String funding(AccountData d,Planner.Goal goal,EquipmentAdvisor.Style style) {
        Long cash=EconomyIntelligence.availableCash(d.bank,goal);
        EconomyIntelligence.Wishlist w=EconomyIntelligence.wishlist(d,cash);
        StringBuilder b=new StringBuilder(section("WISHLIST FUNDING"))
            .append(metric("Cash after allocated savings",gp(cash)));
        if(w.entries.isEmpty()) b.append(sub("Click Edit wishlist above, choose equipment and add it to your wishlist. Return here for its estimated cost."));
        else {
            b.append(metric("Known unowned market subtotal",gp(w.knownCost)))
                .append(sub(w.priced+" priced · "+w.owned+" observed owned · "+w.unknown+" unknown ownership · "+w.unpriced+" missing prices · "+w.nonMarket+" non-market"));
            Long shortfall=w.remaining(cash);
            if(shortfall!=null) b.append(metric("Additional cash for priced wishlist",gp(shortfall)));
            else b.append(sub("Funding gap unavailable while ownership, cash or prices are incomplete."));
            for(GearPlanner.Result r:w.entries) {
                boolean owned=r.ownership==EquipmentAdvisor.Ownership.EQUIPPED || r.ownership==EquipmentAdvisor.Ownership.IN_BANK;
                String state=owned?"Observed owned":!r.entry.tradeable?"Non-market acquisition":r.ownership==EquipmentAdvisor.Ownership.UNKNOWN?"Ownership unknown":gp(r.price);
                b.append("<p><b>").append(esc(r.entry.name)).append("</b><br>").append(GielinorIqPanel.sub(state+" · "+(r.checksMet()?"Listed checks met":"Listed checks incomplete"))).append("</p>");
            }
        }
        b.append(section("AFFORDABLE GEAR OPTIONS"));
        List<GearPlanner.Result> options=EconomyIntelligence.affordable(d,cash,style,false);
        if(options.isEmpty()) b.append(sub("No priced, unobserved options with listed checks met for this style and snapshot budget. Open bank normally if ownership is unknown."));
        else for(GearPlanner.Result r:options.subList(0,Math.min(6,options.size()))) {
            b.append("<p><b>").append(esc(r.entry.name)).append("</b><br>")
                .append(GielinorIqPanel.sub(r.entry.slot+" · "+gp(r.price))).append("</p>");
        }
        b.append(sub("Individual curated options sorted by cost, not damage or best-in-slot. Not a complete loadout; owned variants and other storage may be missed. Options use the current world membership and observed listed requirements. Confirm in-game."));
        b.append(sub(d.advisory.priceUpdated<=0?"Price sample unavailable.":"RuneLite price cache sampled "+time(d.advisory.priceUpdated)+". Quotes may be older."));
        b.append(sub("For supply and skilling estimates, choose Plan skilling supplies on Overview. No automatic purchases or sales."));
        return b.toString();
    }
}
