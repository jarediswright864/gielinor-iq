package com.gielinoriq;

import java.awt.*;
import java.time.*;
import java.time.format.DateTimeFormatter;
import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

/** Read-only planning controls; all interactions are confined to this Swing panel. */
final class AdvisorPanel extends JPanel {
    private static final long serialVersionUID=1L;
    private final JComboBox<EquipmentAdvisor.Style> style=new JComboBox<>(EquipmentAdvisor.Style.values());
    private final JComboBox<GearPlanner.Slot> slot=new JComboBox<>(GearPlanner.Slot.values());
    private final JComboBox<GearPlanner.Entry> wanted=new JComboBox<>(GearPlanner.ENTRIES.toArray(new GearPlanner.Entry[0]));
    private final JCheckBox affordable=new JCheckBox("Within budget only");
    private final JButton toggle=new JButton("Add to wishlist"), funding=new JButton("View funding in Economy");
    private final ToolTabs pages=new ToolTabs();
    private Runnable fundingListener=()->{};
    private boolean membershipOverride;
    private final JEditorPane wishlistText=GielinorIqPanel.area();
    private java.util.function.Consumer<Integer> wishlistListener=item->{};
    private String lastWishlist="";
    private final JComboBox<EconomyAdvisor.Recipe> recipe=new JComboBox<>(EconomyAdvisor.RECIPES.toArray(new EconomyAdvisor.Recipe[0]));
    private final JCheckBox members=new JCheckBox("Members"), self=new JCheckBox("Self-sufficient");
    private final JTextField budget=new JTextField("0");
    private final JButton cash=new JButton("Use bank cash");
    private final JSpinner batch=new JSpinner(new SpinnerNumberModel(100,1,100000,10)), minutes=new JSpinner(new SpinnerNumberModel(60,1,1440,5));
    private final JEditorPane gearText=GielinorIqPanel.area(), economyText=GielinorIqPanel.area();
    private AccountData snapshot;
    private boolean enabled;
    private String lastGear="",lastEconomy="";

    AdvisorPanel() {
        super(new BorderLayout(0,4));
        JPanel choices=new JPanel(new GridLayout(0,1,0,1));
        members.setToolTipText("Plan members content; defaults to the current world. Change for planning only.");
        self.setToolTipText("Hide market and budget estimates; plan from observed ownership and materials.");
        choices.add(members); choices.add(self); add(choices,BorderLayout.NORTH);
        JPanel gear=new JPanel(new BorderLayout(0,4)), economy=new JPanel(new BorderLayout(0,4));
        JPanel gControls=new JPanel(new GridLayout(0,1,0,3));
        slot.setSelectedItem(GearPlanner.Slot.WEAPON); gControls.add(new JLabel("Combat style")); gControls.add(style); gControls.add(new JLabel("Equipment slot")); gControls.add(slot); gControls.add(affordable); gControls.add(new JLabel("Spending limit (GP)")); gControls.add(budget); gControls.add(cash);
        gear.add(gControls,BorderLayout.NORTH); gear.add(GielinorIqPanel.page(gearText),BorderLayout.CENTER);
        JPanel eControls=new JPanel(new GridLayout(0,1,0,3));
        recipe.setPrototypeDisplayValue(EconomyAdvisor.RECIPES.get(1));
        eControls.add(new JLabel("Choose a recipe")); eControls.add(recipe); eControls.add(new JLabel("Batch size (items made)")); eControls.add(batch); eControls.add(new JLabel("Your estimated minutes")); eControls.add(minutes);
        economy.add(eControls,BorderLayout.NORTH); economy.add(GielinorIqPanel.page(economyText),BorderLayout.CENTER);
        JPanel wishlist=new JPanel(new BorderLayout(0,4)), wControls=new JPanel(new GridLayout(0,1,0,3));
        wanted.setPrototypeDisplayValue(GearPlanner.ENTRIES.get(0));
        wControls.add(new JLabel("Choose equipment to save"));
        wControls.add(wanted); wControls.add(toggle); wControls.add(funding);
        wishlist.add(wControls,BorderLayout.NORTH); wishlist.add(GielinorIqPanel.page(wishlistText),BorderLayout.CENTER);
        pages.addTab("Gear",gear); pages.addTab("Resources",economy); pages.addTab("Wishlist",wishlist);
        toggle.addActionListener(e->{if(enabled && snapshot!=null && wanted.getSelectedItem()!=null) wishlistListener.accept(((GearPlanner.Entry)wanted.getSelectedItem()).id);});
        wanted.addActionListener(e->updateWishlistButton());
        funding.addActionListener(e->fundingListener.run());
        slot.addActionListener(e->render()); affordable.addActionListener(e->render()); add(pages,BorderLayout.CENTER);
        style.addActionListener(e->render()); recipe.addActionListener(e->render());
        members.addActionListener(e->{membershipOverride=true;render();}); self.addActionListener(e->{setControls(enabled);render();});
        batch.addChangeListener(e->render()); minutes.addChangeListener(e->render());
        budget.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e){render();}
            public void removeUpdate(DocumentEvent e){render();}
            public void changedUpdate(DocumentEvent e){render();}
        });
        cash.addActionListener(e->{if(snapshot!=null && snapshot.bank!=null && !self.isSelected()) budget.setText(Long.toString(snapshot.bank.cash));});
        clear("Waiting for account data.");
    }
    void openPage(int index) { pages.setSelectedIndex(index); }
    void setFundingListener(Runnable listener) { fundingListener=listener; }
    private void updateWishlistButton() {
        GearPlanner.Entry entry=(GearPlanner.Entry)wanted.getSelectedItem();
        boolean saved=snapshot!=null && entry!=null && snapshot.wishlist.contains(entry.id);
        toggle.setText(saved?"Remove from wishlist":"Add to wishlist");
        toggle.setEnabled(enabled && snapshot!=null && entry!=null);
    }
    void setWishlistListener(java.util.function.Consumer<Integer> listener) { wishlistListener=listener; }
    void clear(String message) {
        snapshot=null; enabled=false; membershipOverride=false; pages.setSelectedIndex(0); style.setSelectedIndex(0); slot.setSelectedItem(GearPlanner.Slot.WEAPON); wanted.setSelectedIndex(0); affordable.setSelected(false); recipe.setSelectedIndex(0);
        members.setSelected(false); self.setSelected(false); budget.setText("0"); batch.setValue(100); minutes.setValue(60);
        setControls(false); lastGear=lastEconomy=lastWishlist="";
        gearText.setText(GielinorIqPanel.html(GielinorIqPanel.esc(message)));
        economyText.setText(GielinorIqPanel.html(GielinorIqPanel.esc(message)));
        wishlistText.setText(GielinorIqPanel.html(GielinorIqPanel.esc(message)));
    }
    void pause(String message) {
        snapshot=null; setControls(false); lastGear=lastEconomy=lastWishlist="";
        // Clear bank-derived budget as well as the result panes; keep non-sensitive mode selections.
        budget.setText("0");
        gearText.setText(GielinorIqPanel.html(GielinorIqPanel.esc(message)));
        economyText.setText(GielinorIqPanel.html(GielinorIqPanel.esc(message)));
        wishlistText.setText(GielinorIqPanel.html(GielinorIqPanel.esc(message)));
    }
    void setControls(boolean on) {
        enabled=on; slot.setEnabled(on); wanted.setEnabled(on); updateWishlistButton(); funding.setEnabled(on && !self.isSelected()); affordable.setEnabled(on && !self.isSelected()); style.setEnabled(on); recipe.setEnabled(on); members.setEnabled(on); self.setEnabled(on); batch.setEnabled(on); minutes.setEnabled(on && !self.isSelected());
        budget.setEnabled(on && !self.isSelected()); cash.setEnabled(on && !self.isSelected() && snapshot!=null && snapshot.bank!=null);
    }
    void update(AccountData data) {
        snapshot=data;
        if(!membershipOverride) members.setSelected(data.membersWorld);
        setControls(true); render();
    }
    boolean membersSelected(){return members.isSelected();}
    boolean selfSelected(){return self.isSelected();}
    EquipmentAdvisor.Style selectedStyle(){return (EquipmentAdvisor.Style)style.getSelectedItem();}
    int batchSize(){return (Integer)batch.getValue();}
    Long enteredBudget(){
        try {long value=Planner.parseGp(budget.getText());return value<0?null:value;}
        catch(RuntimeException e){return null;}
    }
    private static String esc(String s) { return GielinorIqPanel.esc(s); }
    private static String sub(String s) { return GielinorIqPanel.sub(s); }
    private static String section(String s) { return GielinorIqPanel.section(s); }
    private static String metric(String a,String b) { return GielinorIqPanel.metric(a,b); }
    private static String own(EquipmentAdvisor.Ownership ownership) {
        switch(ownership) {
            case EQUIPPED: return "Currently worn";
            case IN_BANK: return "In last bank snapshot";
            case NOT_SEEN: return "Not seen in bank/worn gear";
            default: return "Ownership unknown";
        }
    }
    private static String budgetStatus(EquipmentAdvisor.BudgetStatus status) {
        switch(status) {
            case OWNED: return "Owned in checked storage";
            case WITHIN_BUDGET: return "Within entered budget";
            case ABOVE_BUDGET: return "Above entered budget";
            case SELF_SUFFICIENT: return "Check your own acquisition route";
            default: return "Price or budget unavailable";
        }
    }
    private static String estimated(Long value) { return value==null?"Unavailable":Planner.gp(value)+" GP"; }
    private void render() {
        if(snapshot==null) return;
        boolean member=members.isSelected(), iron=self.isSelected();
        GearPlanner.Slot selectedSlot=(GearPlanner.Slot)slot.getSelectedItem();
        GearPlanner.Worn worn=snapshot.advisory.slots.get(selectedSlot);
        StringBuilder g=new StringBuilder(section("EQUIPMENT PLANNER"))
            .append(metric("Currently worn",worn==null?"Unknown":worn.name))
            .append(sub("Curated examples by slot, not best-in-slot rankings."));
        Long amount=iron?Long.valueOf(0):enteredBudget();
        if(amount==null) g.append("<p>").append(sub("Enter a nonnegative whole-GP budget.")).append("</p>");
        else {
            java.util.List<GearPlanner.Result> results=GearPlanner.evaluate(snapshot,selectedStyle(),selectedSlot,amount,member,iron,affordable.isSelected());
            for(GearPlanner.Result r:results) g.append(gearRow(r,iron));
            if(results.isEmpty()) g.append("<p>").append(sub("No curated examples match this selection. Try another slot or budget.")).append("</p>");
        }
        g.append("<p>").append(sub("Worn gear and cached bank only. Inventory, other storage and alternate item variants may not be recognized. Confirm all restrictions in-game.")).append("</p>");
        if(!iron) g.append("<p>").append(sub(priceNote())).append("</p>");
        String gh=GielinorIqPanel.html(g.toString());
        if(!gh.equals(lastGear)) { GielinorIqPanel.replaceContent(gearText,gh); lastGear=gh; }
        StringBuilder w=new StringBuilder(section("YOUR EQUIPMENT WISHLIST"))
            .append(metric("Saved items",Integer.toString(snapshot.wishlist.size())));
        if(snapshot.wishlist.isEmpty()) w.append(sub("Choose an item and click Add to wishlist. Then open Economy funding to plan the cost."));
        for(GearPlanner.Entry e:GearPlanner.ENTRIES) if(snapshot.wishlist.contains(e.id))
            w.append(gearRow(new GearPlanner.Result(e,snapshot,amount==null?0:amount,member,iron),iron));
        w.append("<p>").append(sub("Wishlist saved per account. No purchases or gear changes are performed.")).append("</p>");
        String wh=GielinorIqPanel.html(w.toString());
        if(!wh.equals(lastWishlist)) { GielinorIqPanel.replaceContent(wishlistText,wh); lastWishlist=wh; }
        EconomyAdvisor.Recipe selected=(EconomyAdvisor.Recipe)recipe.getSelectedItem();
        if(selected==null) return;
        EconomyAdvisor.Estimate e=EconomyAdvisor.estimate(selected,(Integer)batch.getValue(),snapshot.levels,snapshot.bank,snapshot.advisory.prices,member);
        StringBuilder m=new StringBuilder(section("RESOURCE PLAN"))
            .append(metric("Planned output",Planner.gp((long)e.quantity*e.recipe.output.quantity)+" items"))
            .append("<p>").append(sub((e.skillMet()?"Listed skill met":e.recipe.skill+" "+(e.level==null?"?":e.level)+"/"+e.recipe.level)+" · "+e.recipe.note)).append("</p>");
        if(!e.members) m.append("<p>").append(sub("Members-only method; select Members only if you are planning members content.")).append("</p>");
        for(EconomyAdvisor.Need need:e.needs) {
            m.append("<table width='100%' bgcolor='#24262a' cellpadding='5' cellspacing='0'><tr><td><b>").append(esc(need.material.name)).append("</b><br>")
                .append(sub("Required: "+Planner.gp(need.required))).append("<br>")
                .append(sub(need.inBank==null?"Bank quantity unknown":"In last bank: "+Planner.gp(need.inBank)+" · Missing: "+Planner.gp(need.missing())))
                .append("</td></tr></table>");
        }
        if(!iron) {
            m.append(section("MARKET ESTIMATE")).append(metric("Missing materials cost",estimated(e.missingCost)))
                .append(sub("Last bank quantities only; excludes carried supplies. This cost is separate from full input opportunity cost."))
                .append(metric("Input opportunity cost",estimated(e.inputCost)))
                .append(metric("Output value",estimated(e.outputValue))).append(metric("Gross margin before tax",estimated(e.net)))
                .append(metric("Gross GP/hr at your pace",e.net==null?"Unavailable":Planner.gp(EconomyAdvisor.hourly(e.net,(Integer)minutes.getValue()))+" GP"))
                .append("<p>").append(sub("User-entered duration; not guaranteed profit. Excludes GE taxes, tools, price movement and other costs. "+priceNote())).append("</p>");
        } else m.append("<p>").append(sub("Self-sufficient mode: market values hidden. Only resource quantities and skill thresholds are shown.")).append("</p>");
        String mh=GielinorIqPanel.html(m.toString());
        if(!mh.equals(lastEconomy)) { GielinorIqPanel.replaceContent(economyText,mh); lastEconomy=mh; }
    }
    private static String gearRow(GearPlanner.Result r,boolean iron) {
        StringBuilder b=new StringBuilder("<table width='100%' bgcolor='#24262a' cellpadding='5' cellspacing='0'><tr><td><b>")
            .append(esc(r.entry.name)).append("</b><br>").append(sub(own(r.ownership))).append("<br>")
            .append(sub(r.membersBlocked?"Membership required":r.missing.isEmpty()?"Listed levels met":"Levels needed: "+String.join(", ",r.missing)));
        if(r.entry.quest!=null) b.append("<br>").append(sub(r.entry.quest.replace('_',' ')+": "+r.quest.toString().replace('_',' ')));
        if(!r.entry.note.isEmpty()) b.append("<br>").append(sub(r.entry.note));
        if(!iron && r.entry.tradeable) b.append("<br>").append(sub(budgetStatus(r.budget))).append("<br>").append(esc(estimated(r.price)));
        else if(r.ownership!=EquipmentAdvisor.Ownership.IN_BANK && r.ownership!=EquipmentAdvisor.Ownership.EQUIPPED)
            b.append("<br>").append(sub("Check your own acquisition route."));
        return b.append("</td></tr></table>").toString();
    }
    private String priceNote() {
        return snapshot.advisory.priceUpdated<=0?"Cached prices not available.":
            "RuneLite price cache sampled "+DateTimeFormatter.ofPattern("MMM d HH:mm").withZone(ZoneId.systemDefault()).format(Instant.ofEpochMilli(snapshot.advisory.priceUpdated))+". Underlying prices may be older.";
    }
}
