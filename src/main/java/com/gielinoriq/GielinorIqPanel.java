package com.gielinoriq;

import java.awt.*;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.function.BiConsumer;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import net.runelite.client.ui.PluginPanel;

final class GielinorIqPanel extends PluginPanel {
    private static final long serialVersionUID=1L;
    private static final Color GOLD=new Color(224,184,109), INK=new Color(230,231,234), MUTED=new Color(161,166,176), CARD=new Color(47,49,54), GREEN=new Color(133,201,155);
    private final JLabel accountLabel=label("Log in to begin",MUTED,12), status=label(" ",MUTED,11);
    private final JEditorPane overview=area(), bankView=area(), skills=area(), roadmap=area();
    private final JComboBox<Progression.Target> planChoice=new JComboBox<>(Progression.TARGETS.toArray(new Progression.Target[0]));
    private final JComboBox<Progression.Condition> conditionChoice=new JComboBox<>();
    private final JCheckBox confirmed=new JCheckBox("Confirmed manually");
    private final AdvisorPanel advisors=new AdvisorPanel();
    private final EconomyPanel economy=new EconomyPanel();
    enum Section {
        HOME("Home"), NEXT("Next steps"), QUESTS("Quests & unlocks"), SKILLS("Skills"),
        BANK("Bank"), SAVINGS("Savings goal"), TOOLS("Gear & supplies"), ECONOMY("Economy");
        final String label;
        Section(String label) { this.label=label; }
        @Override public String toString() { return label; }
    }
    private final JComboBox<Section> navigation=new JComboBox<>(Section.values());
    private final CardLayout cardLayout=new CardLayout();
    private final JPanel cards=new JPanel(cardLayout);
    private final Map<Section,JComponent> views=new EnumMap<>(Section.class);
    private final java.util.List<JButton> taskButtons=new ArrayList<>();
    private final JLabel startHint=label("Log in to begin",MUTED,11);
    private final FocusPanel focus=new FocusPanel(advisors,this::openFocusTool);
    private final JButton returnEconomy=new JButton("Back to Economy");
    private Planner.Goal activeGoal;
    private Set<String> confirmations=Set.of();
    private final JPanel goalPage=column();
    private final JTextField name=new JTextField(),target=new JTextField(),saved=new JTextField(),rate=new JTextField();
    private final JLabel goalSummary=label("No goal saved",MUTED,12);
    private final JProgressBar progress=new JProgressBar(0,100);
    private final JButton saveButton=new JButton("Save goal"), cashButton=new JButton("Use bank cash");
    private Long account;
    private boolean paused;
    private AccountData current;
    private String overviewText="",bankText="",skillsText="",planText="";
    GielinorIqPanel(BiConsumer<Long,Planner.Goal> onGoal) { this(onGoal,(account,values)->{}); }
    GielinorIqPanel(BiConsumer<Long,Planner.Goal> onGoal,BiConsumer<Long,Set<String>> onConfirm) {
        this(onGoal,onConfirm,(account,item)->{});
    }
    GielinorIqPanel(BiConsumer<Long,Planner.Goal> onGoal,BiConsumer<Long,Set<String>> onConfirm,BiConsumer<Long,Integer> onWishlist) {
        setLayout(new BorderLayout(0,8));
        setBorder(new EmptyBorder(10,7,8,7));
        JPanel heading=column(); heading.setOpaque(false);
        heading.add(label("GIELINOR IQ",GOLD,19));
        heading.add(Box.createVerticalStrut(6)); heading.add(accountLabel);
        add(heading,BorderLayout.NORTH);
        heading.add(Box.createVerticalStrut(5));
        heading.add(label("Choose a tool",MUTED,11));
        navigation.setAlignmentX(Component.LEFT_ALIGNMENT);
        navigation.setMaximumSize(new Dimension(Integer.MAX_VALUE,28));
        heading.add(navigation);
        navigation.setToolTipText("Jump to any planner; Home has a quick-start guide.");
        JPanel home=new JPanel(new BorderLayout(0,5));
        JPanel tasks=new JPanel(new GridLayout(0,1,0,3));
        tasks.setBorder(new EmptyBorder(4,1,4,1));
        tasks.add(label("What do you want to do?",GOLD,13));
        tasks.add(startHint);
        tasks.add(task("Find my next goal",()->showSection(Section.NEXT)));
        tasks.add(task("Plan a quest",()->showSection(Section.QUESTS)));
        tasks.add(task("Review bank / spending",()->{economy.openOverview();showSection(Section.ECONOMY);}));
        tasks.add(task("Set a savings goal",()->showSection(Section.SAVINGS)));
        tasks.add(task("Choose gear / wishlist",()->openAdvice(0)));
        tasks.add(task("Plan skilling supplies",()->openAdvice(1)));
        home.add(tasks,BorderLayout.NORTH); home.add(page(overview),BorderLayout.CENTER);
        addView(Section.HOME,home);
        addView(Section.BANK,page(bankView)); addView(Section.SKILLS,page(skills));
        JScrollPane goalScroll=new JScrollPane(goalPage);
        goalScroll.setBorder(null); goalScroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        addView(Section.SAVINGS,goalScroll);
        JPanel planPage=new JPanel(new BorderLayout(0,4));
        JPanel planControls=new JPanel(new GridLayout(0,1,0,3));
        planControls.add(new JLabel("Choose a quest"));
        planControls.add(planChoice);
        conditionChoice.setPrototypeDisplayValue(new Progression.Condition("","Select prerequisite"));
        planControls.add(new JLabel("Check a prerequisite"));
        planControls.add(conditionChoice); planControls.add(confirmed);
        confirmed.setToolTipText("Only check manually when you have met the selected requirement.");
        planPage.add(planControls,BorderLayout.NORTH);
        planPage.add(page(roadmap),BorderLayout.CENTER);
        advisors.setWishlistListener(item->{if(account!=null && current!=null && !paused) onWishlist.accept(account,item);});
        addView(Section.QUESTS,planPage); addView(Section.TOOLS,advisors);
        addView(Section.NEXT,focus); addView(Section.ECONOMY,economy);
        economy.setNavigation(()->showSection(Section.SAVINGS),()->openAdvice(2),
            ()->showSection(Section.BANK),()->openAdvice(1),()->openAdvice(0));
        advisors.setFundingListener(()->{economy.openFunding();showSection(Section.ECONOMY);});
        navigation.addActionListener(e -> {
            Section selected=selectedSection();
            cardLayout.show(cards,selected.name());
            refreshFocus(); refreshEconomy();
        });
        planChoice.addActionListener(e -> { updateConditions(); renderPlan(); });
        conditionChoice.addActionListener(e -> syncConfirmation());
        confirmed.addActionListener(e -> {
            if(account==null || current==null || !confirmed.isEnabled() || conditionChoice.getSelectedItem()==null) return;
            Progression.Condition selected=(Progression.Condition)conditionChoice.getSelectedItem();
            Set<String> copy=new HashSet<>(confirmations);
            if(confirmed.isSelected()) copy.add(selected.id); else copy.remove(selected.id);
            confirmations=Progression.validConfirmations(copy);
            onConfirm.accept(account,confirmations); renderPlan(); refreshFocus();
        });
        updateConditions();
        add(cards,BorderLayout.CENTER);
        status.setVerticalAlignment(SwingConstants.TOP); add(status,BorderLayout.SOUTH);
        goalPage.setBorder(new EmptyBorder(10,8,10,8));
        goalPage.add(label("Savings planner",GOLD,15)); goalPage.add(Box.createVerticalStrut(5));
        goalPage.add(label("<html>Enter what you want, its cost, and GP already set aside. Save to update Economy.</html>",MUTED,11));
        goalPage.add(Box.createVerticalStrut(8));
        addField("Goal name",name,"e.g. Bow of faerdhinen");
        addField("Target GP",target,"e.g. 150m");
        addField("Allocated savings",saved,"e.g. 25m");
        addField("Estimated GP/hour",rate,"e.g. 2.4m");
        goalPage.add(cashButton); goalPage.add(Box.createVerticalStrut(5)); goalPage.add(saveButton);
        goalPage.add(Box.createVerticalStrut(12));
        progress.setStringPainted(true); progress.setForeground(GREEN); progress.setAlignmentX(Component.LEFT_ALIGNMENT); progress.setMaximumSize(new Dimension(Integer.MAX_VALUE,19));
        progress.setPreferredSize(new Dimension(160,19)); goalPage.add(progress); goalPage.add(Box.createVerticalStrut(8)); goalPage.add(goalSummary);
        goalPage.add(Box.createVerticalStrut(6)); goalPage.add(label("<html>Use GP you intend to save, not total bank value. Rate is optional (0 = unknown).</html>",MUTED,11));
        goalPage.add(Box.createVerticalStrut(5)); goalPage.add(returnEconomy);
        returnEconomy.addActionListener(e->{economy.openOverview();showSection(Section.ECONOMY);});
        saveButton.addActionListener(e -> {
            if(account==null) return;
            try {
                Planner.Goal candidate=new Planner.Goal(name.getText(),Planner.parseGp(target.getText()),Planner.parseGp(saved.getText()),Planner.parseGp(rate.getText()));
                onGoal.accept(account,candidate);
                goalSummary.setText("Saving...");
            } catch(RuntimeException ex) { goalSummary.setText("<html>Check goal name and amounts. Use whole GP, or k/m/b suffixes.</html>"); }
        });
        cashButton.addActionListener(e -> {
            if(current!=null && current.bank!=null) saved.setText(Long.toString(current.bank.cash));
        });
        showOffline("Log in to view your account.");
    }
    private JButton task(String title,Runnable action) {
        JButton button=new JButton(title);
        button.setFont(new Font(Font.SANS_SERIF,Font.BOLD,11));
        button.setHorizontalAlignment(SwingConstants.LEFT);
        button.setMargin(new Insets(3,6,3,6));
        button.addActionListener(e->action.run());
        taskButtons.add(button);
        return button;
    }
    private void addView(Section section,JComponent view) {
        views.put(section,view);
        cards.add(view,section.name());
    }
    // Navigation is entirely inside the plugin sidebar; it never opens an in-game interface.
    void showSection(Section section) {
        navigation.setSelectedItem(section);
        cardLayout.show(cards,section.name());
    }
    Section selectedSection() { return (Section)navigation.getSelectedItem(); }
    JComponent sectionView(Section section) { return views.get(section); }
    private void openAdvice(int page) {
        advisors.openPage(page);
        showSection(Section.TOOLS);
    }
    private void openFocusTool(FocusPanel.Area area) {
        switch(area) {
            case QUESTS: case ENDGAME: showSection(Section.QUESTS); break;
            case SKILLS: showSection(Section.SKILLS); break;
            case SAVINGS: showSection(Section.SAVINGS); break;
            case RESOURCES: openAdvice(1); break;
            default: openAdvice(0); break;
        }
    }
    private void addField(String title,JTextField field,String hint) {
        goalPage.add(label(title,MUTED,11)); field.setToolTipText(hint);
        field.setMaximumSize(new Dimension(Integer.MAX_VALUE,27)); field.setAlignmentX(Component.LEFT_ALIGNMENT);
        goalPage.add(field); goalPage.add(Box.createVerticalStrut(7));
    }
    private static JPanel column() { JPanel p=new JPanel(); p.setLayout(new BoxLayout(p,BoxLayout.Y_AXIS)); return p; }
    private static JLabel label(String value,Color color,int size) {
        JLabel l=new JLabel(value); l.setForeground(color); l.setFont(new Font(Font.SANS_SERIF,Font.BOLD,size)); l.setAlignmentX(Component.LEFT_ALIGNMENT); return l;
    }
    static JEditorPane area() {
        JEditorPane a=new JEditorPane("text/html",""); a.setEditable(false);
        a.putClientProperty(JEditorPane.HONOR_DISPLAY_PROPERTIES,Boolean.TRUE);
        a.setBackground(CARD); a.setForeground(INK); a.setFont(new Font(Font.SANS_SERIF,Font.PLAIN,12)); a.setBorder(new EmptyBorder(5,5,5,5)); return a;
    }
    static String html(String contents) {
        return "<html><body style='background-color:#2f3136;color:#e6e7ea;font-family:sans-serif;font-size:11pt;margin:5px;'>"+contents+"</body></html>";
    }
    static String section(String title) {
        return "<p style='color:#e0b86d;font-size:10pt;font-weight:bold;margin-top:9px;margin-bottom:5px;'>"+title+"</p>";
    }
    static String sub(String text) {
        return "<span style='color:#a1a6b0;font-size:10pt;'>"+esc(text)+"</span>";
    }
    static String metric(String caption,String value) {
        return "<table width='100%' bgcolor='#24262a' cellpadding='6' cellspacing='0'><tr><td>"+sub(caption)+"<br><span style='font-size:15pt;font-weight:bold;color:#e0b86d;'>"+esc(value)+"</span></td></tr></table>";
    }
    static void replaceContent(JEditorPane pane,String contents) {
        JViewport viewport=(JViewport)SwingUtilities.getAncestorOfClass(JViewport.class,pane);
        Point pos=viewport==null?null:viewport.getViewPosition();
        pane.setText(contents); pane.setCaretPosition(0);
        if(viewport!=null && pos!=null) SwingUtilities.invokeLater(() -> viewport.setViewPosition(pos));
    }
    static JScrollPane page(JEditorPane area) {
        JScrollPane p=new JScrollPane(area); p.setBorder(null); p.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER); return p;
    }
    private void fieldsEnabled(boolean yes) {
        for(JTextField f:new JTextField[]{name,target,saved,rate}) f.setEnabled(yes);
        saveButton.setEnabled(yes); cashButton.setEnabled(yes && current!=null && current.bank!=null);
        returnEconomy.setEnabled(yes);
        for(JButton button:taskButtons) button.setEnabled(yes);
        planChoice.setEnabled(yes); conditionChoice.setEnabled(yes); confirmed.setEnabled(yes && current!=null); if(yes) syncConfirmation(); advisors.setControls(yes && current!=null);
    }
    void showOffline(String message) {
        account=null; current=null; activeGoal=null; paused=false; confirmations=Set.of(); syncConfirmation(); advisors.clear(message); focus.clear(message); economy.clear(message);
        accountLabel.setText("<html>"+esc(message)+"</html>"); accountLabel.setToolTipText(message); status.setText(" ");
        startHint.setText("Log in to use the planners.");
        overview.setText(html(esc(message))); bankView.setText(html(esc(message))); skills.setText(html(esc(message))); roadmap.setText(html(esc(message))); overviewText=bankText=skillsText=planText="";
        editFields(null); fieldsEnabled(false); goalView(null);
        showSection(Section.HOME);
    }
    void pause(String message) {
        paused=true; current=null;
        startHint.setText("Waiting for connection...");
        accountLabel.setText("<html>"+esc(message)+"</html>"); accountLabel.setToolTipText(message); status.setText(" ");
        overview.setText(html(esc(message))); bankView.setText(html(esc(message))); skills.setText(html(esc(message))); roadmap.setText(html(esc(message)));
        overviewText=bankText=skillsText=planText="";
        confirmed.setSelected(false); advisors.pause(message); focus.clear(message); economy.clear(message);
        editFields(null); goalView(null); fieldsEnabled(false);
    }
    void goalRejected(long hash) {
        if(Objects.equals(account,hash)) goalSummary.setText("<html>Account unavailable. Try again after reconnecting.</html>");
    }
    void setAccount(long hash,Planner.Goal goal) { setAccount(hash,goal,Set.of()); }
    void setAccount(long hash,Planner.Goal goal,Set<String> selection) {
        showOffline("Loading account data.");
        account=hash; current=null; activeGoal=goal; confirmations=Set.copyOf(selection); syncConfirmation(); focus.clear("Waiting for account data.");
        advisors.clear("Waiting for account data.");
        paused=true; fieldsEnabled(false);
    }
    private void updateConditions() {
        Progression.Target t=(Progression.Target)planChoice.getSelectedItem();
        conditionChoice.setModel(new DefaultComboBoxModel<>(t==null?new Progression.Condition[0]:t.conditions.toArray(new Progression.Condition[0])));
        syncConfirmation();
    }
    private void syncConfirmation() {
        Progression.Condition c=(Progression.Condition)conditionChoice.getSelectedItem();
        Progression.Target target=(Progression.Target)planChoice.getSelectedItem();
        QuestProgress quests=current==null?QuestProgress.EMPTY:current.quests;
        boolean finished=target!=null && Progression.state(target,quests)==QuestProgress.State.FINISHED;
        QuestProgress.State state=c==null?QuestProgress.State.UNKNOWN:Progression.state(c,quests);
        confirmed.setSelected(!finished && c!=null && Progression.met(c,quests,confirmations));
        confirmed.setText(state==QuestProgress.State.UNKNOWN?"Confirmed manually":"Quest journal");
        confirmed.setEnabled(current!=null && !paused && !finished && c!=null && state==QuestProgress.State.UNKNOWN);
        conditionChoice.setEnabled(current!=null && !paused && !finished);
        confirmed.setToolTipText(c==null?"":Progression.status(c,quests,confirmations));
        conditionChoice.setToolTipText(c==null?"":c.label);
    }
    private void editFields(Planner.Goal goal) {
        name.setText(goal==null?"":goal.name);
        target.setText(goal==null?"":Long.toString(goal.target));
        saved.setText(goal==null?"0":Long.toString(goal.saved));
        rate.setText(goal==null?"0":Long.toString(goal.perHour));
    }
    void goalSaved(long hash,Planner.Goal goal,String warning) {
        if(!Objects.equals(account,hash)) return;
        activeGoal=goal; if(!paused) { goalView(goal); refreshFocus(); refreshEconomy(); }
        if(!warning.isEmpty()) status.setText("<html>"+warning+"</html>");
    }
    private void goalView(Planner.Goal goal) {
        progress.setValue(goal==null?0:goal.percent());
        if(goal==null) goalSummary.setText("No goal saved");
        else goalSummary.setText("<html><b>"+esc(goal.name)+"</b><br>"+Planner.gp(goal.remaining())+" GP remaining<br>"+
            (Double.isNaN(goal.hours())?"Set GP/hour to estimate time":String.format(Locale.US,"%.1f hours at your rate",goal.hours()))+"</html>");
    }
    void render(long hash,AccountData data,String warning) {
        if(!Objects.equals(account,hash)) return;
        if(paused) { paused=false; editFields(activeGoal); goalView(activeGoal); }
        current=data; confirmations=data.confirmations; syncConfirmation(); fieldsEnabled(true); advisors.update(data); refreshFocus(); refreshEconomy();
        startHint.setText(data.bank==null?"<html>First, open your bank in-game.</html>":"<html>Bank captured. Choose a task below.</html>");
        accountLabel.setText(data.name==null?"Logged in":"<html>"+esc(data.name)+"</html>"); accountLabel.setToolTipText(data.name);
        status.setText(warning.isEmpty()?"<html>Read-only · local data</html>":"<html>"+warning+"</html>");
        StringBuilder home=new StringBuilder(section("RECOMMENDED PRIORITIES"));
        java.util.List<AccountIntelligence.Priority> priorities=AccountIntelligence.priorities(data,data.membersWorld);
        if(priorities.isEmpty()) home.append(sub("No verified opportunities in the current planner. Try Next steps or Quests & unlocks."));
        for(AccountIntelligence.Priority p:priorities) home.append("<table width='100%' bgcolor='#24262a' cellpadding='5' cellspacing='0'><tr><td><b>"+esc(p.title)+"</b><br>"+sub(p.reason)+"</td></tr></table>");
        home.append("<p>").append(sub("Planning suggestions, not eligibility or training-time estimates.")).append("</p>")
            .append(section("ACCOUNT INTELLIGENCE"))
            .append(accountProgress(data))
            .append(section("ACCOUNT OVERVIEW"))
            .append(metric("Total level",Planner.gp(data.totalLevel())))
            .append(metric("Session XP","+"+Planner.gp(data.sessionXp)))
            .append("<p>").append(sub("Lifetime XP: "+Planner.gp(data.totalXp()))).append("</p>")
            .append(section("BANK ESTIMATE"))
            .append(data.bank==null?sub("Open your bank to scan."):metric("Estimated value",Planner.gp(data.bank.total)+" GP"))
            .append(section("NEXT SKILL MILESTONES"));
        java.util.List<Planner.Milestone> milestones=Planner.recommendations(data.levels);
        if(milestones.isEmpty()) home.append(sub("No listed milestones remain."));
        else for(Planner.Milestone m:milestones.subList(0,Math.min(5,milestones.size())))
            home.append("<table width='100%' bgcolor='#24262a' cellpadding='6' cellspacing='0'><tr><td><b>")
                .append(pretty(m.skill)).append(" ").append(m.level).append(" &rarr; ").append(m.target).append("</b><br>")
                .append(esc(m.benefit)).append("<br>").append(sub((m.target-m.level)+" levels remaining")).append("</td></tr></table>");
        home.append("<p>").append(sub("Ranked by levels remaining. Other unlock requirements may apply.")).append("</p>");
        String h=html(home.toString());
        if(!h.equals(overviewText)) { replaceContent(overview,h); overviewText=h; }
        StringBuilder b=new StringBuilder(section("BANK INSIGHTS"));
        if(data.bank==null) b.append(sub("Open the main bank to capture its contents."));
        else {
            AccountData.Bank bank=data.bank;
            b.append(metric("Estimated value",Planner.gp(bank.total)+" GP"))
                .append(metric("Bank coins + tokens",Planner.gp(bank.cash)+" GP"))
                .append("<p>").append(sub(bank.items.size()+" unique item IDs · "+bank.unpriced+" unpriced")).append("<br>")
                .append(sub("Last snapshot: "+DateTimeFormatter.ofPattern("MMM d, HH:mm").withZone(ZoneId.systemDefault()).format(Instant.ofEpochMilli(bank.updated)))).append("</p>")
                .append(section("MOST VALUABLE STACKS"));
            int count=0;
            for(AccountData.Stack item:bank.items) {
                if(item.price<=0 || count++>=10) break;
                b.append("<table width='100%' bgcolor='#24262a' cellpadding='5' cellspacing='0'><tr><td><b>").append(esc(item.name))
                    .append("</b> &times; ").append(Planner.gp(item.quantity)).append("<br><span style='color:#85c99b;'>").append(Planner.gp(item.value())).append(" GP</span></td></tr></table>");
            }
            b.append("<p>").append(sub("RuneLite cached prices; excludes unpriced items and other storage. Not guaranteed sale value.")).append("</p>");
        }
        String bt=html(b.toString()); if(!bt.equals(bankText)) { replaceContent(bankView,bt); bankText=bt; }
        StringBuilder sk=new StringBuilder(section("SKILLS")).append("<p>").append(sub("Live base levels · XP gained this login session")).append("</p>");
        data.levels.forEach((skill,level) -> sk.append("<table width='100%' bgcolor='#24262a' cellpadding='5' cellspacing='0'><tr><td><b>").append(pretty(skill)).append("</b> &middot; ").append(level).append("<br>").append(sub(Planner.gp(data.xp.getOrDefault(skill,0))+" XP"+(data.sessionBySkill.getOrDefault(skill,0)>0?" · +"+Planner.gp(data.sessionBySkill.get(skill)):""))).append("</td></tr></table>"));
        String st=html(sk.toString()); if(!st.equals(skillsText)) { replaceContent(skills,st); skillsText=st; }
        renderPlan();
    }
    private void refreshEconomy() {
        if(current!=null && selectedSection()==Section.ECONOMY) economy.update(current,activeGoal,advisors.selfSelected());
    }
    private void refreshFocus() {
        if(current!=null && selectedSection()==Section.NEXT) focus.update(current,activeGoal,confirmations);
    }
    private void renderPlan() {
        if(current==null || planChoice.getSelectedItem()==null) return;
        Progression.Report report=Progression.assess((Progression.Target)planChoice.getSelectedItem(),current.levels,current.xp,confirmations,current.quests);
        StringBuilder p=new StringBuilder(section("QUEST JOURNAL"));
        QuestProgress journal=current.quests;
        if(journal.catalog.isEmpty()) p.append(sub("Reading quest journal. Manual checks remain available."));
        else p.append(metric("RuneLite quest entries complete",journal.count(QuestProgress.State.FINISHED)+" / "+journal.catalog.size()))
            .append("<p>").append(sub(journal.count(QuestProgress.State.IN_PROGRESS)+" in progress · "+journal.count(QuestProgress.State.NOT_STARTED)+" not started · "+journal.count(QuestProgress.State.UNKNOWN)+" unknown")).append("</p>");
        long done=Progression.TARGETS.stream().filter(t->Progression.state(t,journal)==QuestProgress.State.FINISHED).count();
        p.append("<p>").append(sub("Planner quests completed: "+done+" / "+Progression.TARGETS.size())).append("</p>");
        if(report.questState==QuestProgress.State.FINISHED) {
            p.append(metric(report.target.name,"Completed")).append("<p>").append(sub("Quest journal confirms completion. No prerequisite checks needed.")).append("</p>");
        } else {
        p.append(section(report.questState==QuestProgress.State.IN_PROGRESS?"IN PROGRESS":"SKILL REQUIREMENTS"))
            .append(metric("Base-level requirements met",report.met+" / "+report.requirements.size()))
            .append("<p>").append(sub(report.listedChecksMet()?"All listed checks met or manually confirmed. Not a guarantee of quest eligibility.":"Unknown levels and unconfirmed conditions are not counted as complete.")).append("</p>");
        for(Progression.Requirement row:report.requirements) {
            p.append("<table width='100%' bgcolor='#24262a' cellpadding='5' cellspacing='0'><tr><td><b>")
                .append(pretty(row.skill)).append(" ").append(row.actual==null?"?":row.actual).append(" / ").append(row.required).append("</b><br>")
                .append(sub(row.met()?"Met":row.actual==null?"Unknown":row.missingLevels()+" levels remaining"+(row.missingXp()==null?"":" · "+Planner.gp(row.missingXp())+" XP"))).append("</td></tr></table>");
        }
        p.append(metric("Listed prerequisites",report.confirmed+" / "+report.target.conditions.size()));
        for(Progression.Condition c:report.target.conditions)
            p.append("<p>").append(sub(Progression.status(c,journal,confirmations)+": "+c.label)).append("</p>");
        p.append("<p>").append(sub(report.target.note+" Use the selector for conditions not known to the quest journal.")).append("</p>");
        }
        if(done==Progression.TARGETS.size()) p.append(endgame(current));
        if(!journal.catalog.isEmpty()) {
            p.append(section("UNFINISHED QUEST ENTRIES"));
            if(journal.allFinished()) p.append(sub("Every observed RuneLite quest entry is complete. Check the in-game journal for any additional entries."));
            else {
                for(QuestProgress.State state:new QuestProgress.State[]{QuestProgress.State.IN_PROGRESS,QuestProgress.State.NOT_STARTED})
                    journal.catalog.stream().filter(e->journal.state(e.key)==state)
                        .sorted(Comparator.comparing(e->e.name)).forEach(e->p.append("<p>").append(sub((state==QuestProgress.State.IN_PROGRESS?"In progress: ":"Not started: ")+e.name)).append("</p>"));
                if(journal.count(QuestProgress.State.UNKNOWN)>0) p.append(sub("Unknown entries omitted until their state is available."));
            }
        }
        String text=html(p.toString()); if(!text.equals(planText)) { replaceContent(roadmap,text); planText=text; }
    }
    static String endgame(AccountData data) {
        StringBuilder b=new StringBuilder(section("ENDGAME PROGRESSION"));
        long maxed=data.levels.values().stream().filter(level->level>=99).count();
        b.append(metric("Observed skills at 99",maxed+" / "+data.levels.size()));
        java.util.List<Endgame.SkillGoal> next=Endgame.skills(data);
        if(next.isEmpty()) b.append("<p>").append(sub("All observed skills are at least 99. Check in-game max cape eligibility.")).append("</p>");
        for(Endgame.SkillGoal g:next.subList(0,Math.min(5,next.size())))
            b.append("<p><b>").append(pretty(g.skill)).append(" ").append(g.level).append(" → 99</b><br>").append(sub(Planner.gp(g.xpRemaining)+" XP remaining")).append("</p>");
        b.append(achievementDetails(data));
        return b.toString();
    }
    static String accountProgress(AccountData data) {
        AchievementProgress a=data.achievements;
        long maxed=data.levels.values().stream().filter(v->v>=99).count();
        StringBuilder b=new StringBuilder(metric("Observed skills at 99",maxed+" / "+data.levels.size()));
        if(data.quests.catalog.isEmpty()) b.append(metric("Quest journal","Reading..."));
        else b.append(metric("Quest entries complete",data.quests.count(QuestProgress.State.FINISHED)+" / "+data.quests.catalog.size()))
            .append(sub(data.quests.count(QuestProgress.State.UNKNOWN)+" unknown entries"));
        b.append(metric("Diary tiers reported complete",a.diaries.isEmpty()?"Unknown":a.completedDiaries()+" / 48"));
        if(!a.diaries.isEmpty() && a.diaries.size()<48) b.append(sub((48-a.diaries.size())+" unknown tiers"));
        b.append(metric("Combat achievement points",a.combatPoints==null?"Unknown":Planner.gp(a.combatPoints)));
        b.append(metric("Collection log",a.collectionCount==null?"Unknown":Planner.gp(a.collectionCount)+" / "+Planner.gp(a.collectionMax)));
        b.append("<p>").append(sub(data.membersWorld?"Client-reported journal counters. Open the in-game journals if values seem stale.":"Diary, combat and collection counters are paused outside members worlds.")).append("</p>");
        return b.toString();
    }
    static String achievementDetails(AccountData data) {
        AchievementProgress a=data.achievements;
        StringBuilder b=new StringBuilder(section("ACHIEVEMENT DIARIES"));
        if(a.diaries.isEmpty()) b.append(sub("Diary data unavailable."));
        else for(String region:AchievementProgress.REGIONS) {
            b.append("<p><b>").append(esc(region)).append("</b> ").append(a.completedIn(region)).append(" / 4<br>");
            for(String tier:AchievementProgress.TIERS) {
                Boolean state=a.diaries.get(AchievementProgress.key(region,tier));
                b.append(sub(tier+": "+(state==null?"Unknown":state?"Complete":"Not marked complete"))).append("<br>");
            }
            b.append("</p>");
        }
        b.append(section("COMBAT ACHIEVEMENTS"));
        if(a.combatPoints==null) b.append(sub("Points unavailable."));
        else b.append(metric("Client-reported points",Planner.gp(a.combatPoints)));
        for(String tier:AchievementProgress.COMBAT_TIERS) b.append("<p>").append(sub(tier+": "+(a.combatTasks.containsKey(tier)?a.combatTasks.get(tier)+" tasks complete":"Unknown"))).append("</p>");
        b.append(section("COLLECTION LOG")).append(a.collectionCount==null?sub("Collection count unavailable. Open the log in-game."):metric("Entries reported",a.collectionCount+" / "+a.collectionMax));
        b.append("<p>").append(sub("Counters are read-only. No diary task requirements, combat tier eligibility or individual collection items are inferred.")).append("</p>");
        return b.toString();
    }
    private static String pretty(String s) { return s.substring(0,1)+s.substring(1).toLowerCase(Locale.ROOT); }
    static String esc(String s) { return s.replace("&","&amp;").replace("<","&lt;").replace(">","&gt;"); }
}
