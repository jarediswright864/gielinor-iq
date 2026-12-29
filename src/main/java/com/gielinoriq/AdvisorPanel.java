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
        JPanel choices=new JPanel(new GridLayout(1,2));
        choices.add(members); choices.add(self); add(choices,BorderLayout.NORTH);
        JTabbedPane pages=new JTabbedPane();
        JPanel gear=new JPanel(new BorderLayout(0,4)), economy=new JPanel(new BorderLayout(0,4));
        JPanel gControls=new JPanel(new GridLayout(0,1,0,3));
        gControls.add(style); gControls.add(new JLabel("Acquisition budget (GP)")); gControls.add(budget); gControls.add(cash);
        gear.add(gControls,BorderLayout.NORTH); gear.add(GielinorIqPanel.page(gearText),BorderLayout.CENTER);
        JPanel eControls=new JPanel(new GridLayout(0,1,0,3));
        recipe.setPrototypeDisplayValue(EconomyAdvisor.RECIPES.get(1));
        eControls.add(recipe); eControls.add(new JLabel("Batch size (items made)")); eControls.add(batch); eControls.add(new JLabel("Your estimated minutes")); eControls.add(minutes);
        economy.add(eControls,BorderLayout.NORTH); economy.add(GielinorIqPanel.page(economyText),BorderLayout.CENTER);
        pages.addTab("Gear",gear); pages.addTab("Resources",economy); add(pages,BorderLayout.CENTER);
        style.addActionListener(e->render()); recipe.addActionListener(e->render());
        members.addActionListener(e->render()); self.addActionListener(e->{setControls(enabled);render();});
        batch.addChangeListener(e->render()); minutes.addChangeListener(e->render());
        budget.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e){render();}
            public void removeUpdate(DocumentEvent e){render();}
            public void changedUpdate(DocumentEvent e){render();}
        });
        cash.addActionListener(e->{if(snapshot!=null && snapshot.bank!=null && !self.isSelected()) budget.setText(Long.toString(snapshot.bank.cash));});
        clear("Waiting for account data.");
    }
    void clear(String message) {
        snapshot=null; enabled=false; style.setSelectedIndex(0); recipe.setSelectedIndex(0);
        members.setSelected(false); self.setSelected(false); budget.setText("0"); batch.setValue(100); minutes.setValue(60);
        setControls(false); lastGear=lastEconomy="";
        gearText.setText(GielinorIqPanel.html(GielinorIqPanel.esc(message)));
        economyText.setText(GielinorIqPanel.html(GielinorIqPanel.esc(message)));
    }
    void pause(String message) {
        snapshot=null; setControls(false); lastGear=lastEconomy="";
        // Clear bank-derived budget as well as the result panes; keep non-sensitive mode selections.
        budget.setText("0");
        gearText.setText(GielinorIqPanel.html(GielinorIqPanel.esc(message)));
        economyText.setText(GielinorIqPanel.html(GielinorIqPanel.esc(message)));
    }
    void setControls(boolean on) {
        enabled=on; style.setEnabled(on); recipe.setEnabled(on); members.setEnabled(on); self.setEnabled(on); batch.setEnabled(on); minutes.setEnabled(on && !self.isSelected());
        budget.setEnabled(on && !self.isSelected()); cash.setEnabled(on && !self.isSelected() && snapshot!=null && snapshot.bank!=null);
    }
    void update(AccountData data) { snapshot=data; setControls(true); render(); }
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
        StringBuilder g=new StringBuilder(section("WEAPON SHORTLIST")).append(sub("Static options; not ranked by DPS or combat effectiveness."))
            .append(metric("Current main-hand",snapshot.advisory.currentWeapon==null?"Unknown":snapshot.advisory.currentWeapon));
        long amount=0; boolean valid=true;
        if(!iron) try { amount=Planner.parseGp(budget.getText()); if(amount<0) valid=false; } catch(RuntimeException e) { valid=false; }
        if(!valid) g.append("<p>").append(sub("Enter a nonnegative whole-GP budget.")).append("</p>");
        else {
            for(EquipmentAdvisor.Result r:EquipmentAdvisor.evaluate((EquipmentAdvisor.Style)style.getSelectedItem(),snapshot.levels,snapshot.advisory.equipped,snapshot.bank,snapshot.advisory.prices,amount,member,iron)) {
                g.append("<table width='100%' bgcolor='#24262a' cellpadding='5' cellspacing='0'><tr><td><b>").append(esc(r.option.name)).append("</b><br>")
                 .append(sub(own(r.ownership))).append("<br>").append(sub(r.membershipBlocked?"Membership required":r.listedLevelsMet()?"Listed levels met":"Levels needed: "+String.join(", ",r.missing)));
                if(!r.option.condition.isEmpty()) g.append("<br>").append(sub("Check: "+r.option.condition));
                if(!iron) g.append("<br>").append(sub(budgetStatus(r.budgetStatus))).append("<br>").append(esc(estimated(r.price)));
                else if(r.ownership!=EquipmentAdvisor.Ownership.IN_BANK && r.ownership!=EquipmentAdvisor.Ownership.EQUIPPED)
                    g.append("<br>").append(sub("Check your own acquisition route."));
                g.append("</td></tr></table>");
            }
        }
        g.append("<p>").append(sub("Worn gear and cached bank only; carried inventory and other storage not checked. Confirm all restrictions in-game.")).append("</p>");
        if(!iron) g.append("<p>").append(sub(priceNote())).append("</p>");
        String gh=GielinorIqPanel.html(g.toString());
        if(!gh.equals(lastGear)) { GielinorIqPanel.replaceContent(gearText,gh); lastGear=gh; }
        EconomyAdvisor.Recipe selected=(EconomyAdvisor.Recipe)recipe.getSelectedItem();
        if(selected==null) return;
        EconomyAdvisor.Estimate e=EconomyAdvisor.estimate(selected,(Integer)batch.getValue(),snapshot.levels,snapshot.bank,snapshot.advisory.prices,member);
        StringBuilder m=new StringBuilder(section("RESOURCE PLAN"))
            .append(metric("Planned output",Planner.gp((long)e.quantity*e.recipe.output.quantity)+" items"))
            .append("<p>").append(sub((e.skillMet()?"Listed skill met":e.recipe.skill+" "+(e.level==null?"?":e.level)+"/"+e.recipe.level)+" · "+e.recipe.note)).append("</p>");
        if(!e.members) m.append("<p>").append(sub("Members-only method; select Members only if applicable.")).append("</p>");
        for(EconomyAdvisor.Need need:e.needs) {
            m.append("<table width='100%' bgcolor='#24262a' cellpadding='5' cellspacing='0'><tr><td><b>").append(esc(need.material.name)).append("</b><br>")
                .append(sub("Required: "+Planner.gp(need.required))).append("<br>")
                .append(sub(need.inBank==null?"Bank quantity unknown":"In last bank: "+Planner.gp(need.inBank)+" · Missing: "+Planner.gp(need.missing())))
                .append("</td></tr></table>");
        }
        if(!iron) {
            m.append(section("MARKET ESTIMATE")).append(metric("Input opportunity cost",estimated(e.inputCost)))
                .append(metric("Output value",estimated(e.outputValue))).append(metric("Gross margin before tax",estimated(e.net)))
                .append(metric("Gross GP/hr at your pace",e.net==null?"Unavailable":Planner.gp(EconomyAdvisor.hourly(e.net,(Integer)minutes.getValue()))+" GP"))
                .append("<p>").append(sub("User-entered duration; not guaranteed profit. Excludes GE taxes, tools, price movement and other costs. "+priceNote())).append("</p>");
        } else m.append("<p>").append(sub("Self-sufficient mode: market values hidden. Only resource quantities and skill thresholds are shown.")).append("</p>");
        String mh=GielinorIqPanel.html(m.toString());
        if(!mh.equals(lastEconomy)) { GielinorIqPanel.replaceContent(economyText,mh); lastEconomy=mh; }
    }
    private String priceNote() {
        return snapshot.advisory.priceUpdated<=0?"Cached prices not available.":
            "RuneLite price cache sampled "+DateTimeFormatter.ofPattern("MMM d HH:mm").withZone(ZoneId.systemDefault()).format(Instant.ofEpochMilli(snapshot.advisory.priceUpdated))+". Underlying prices may be older.";
    }
}
