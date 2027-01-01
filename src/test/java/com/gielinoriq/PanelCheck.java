package com.gielinoriq;

import java.util.*;
import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.concurrent.atomic.AtomicReference;

public final class PanelCheck {
    public static void main(String[] args) throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            AtomicReference<Planner.Goal> submitted=new AtomicReference<>();
            AtomicReference<Set<String>> checked=new AtomicReference<>();
            AtomicReference<Integer> wanted=new AtomicReference<>();
            GielinorIqPanel panel=new GielinorIqPanel((id,goal)->submitted.set(goal),(id,checks)->checked.set(checks),(id,item)->{if(id!=1) throw new AssertionError("Wishlist account mismatch"); wanted.set(item);});
            AccountData.Bank bank=new AccountData.Bank(System.currentTimeMillis(),java.util.List.of(new AccountData.Stack(995,"Coins",1000,1)));
            panel.setAccount(1,new Planner.Goal("Example",10000,500,1000));
            AccountData synthetic=new AccountData("Test player",new AccountData.Skills(1000,Map.of("SLAYER",80,"PRAYER",40,"FLETCHING",70,"ATTACK",60),Map.of("SLAYER",2000000,"PRAYER",50000,"FLETCHING",737627,"ATTACK",273742)),bank,Map.of("SLAYER",1500),Set.of(),new AccountData.Advisory(Set.of(4587),"Dragon scimitar",Map.of(1333,15000L,4587,60000L,66,150L,1515,100L),System.currentTimeMillis()));
            panel.render(1,synthetic,"");
            panel.setSize(225,650);
            layout(panel);
            BufferedImage image=new BufferedImage(225,650,BufferedImage.TYPE_INT_ARGB);
            Graphics2D g=image.createGraphics(); panel.paint(g); g.dispose();
            if(args.length>0) { try { javax.imageio.ImageIO.write(image,"png",new java.io.File(args[0])); } catch(java.io.IOException e) { throw new java.io.UncheckedIOException(e); } }
            JButton save=find(panel,JButton.class,"Save goal"); JButton cash=find(panel,JButton.class,"Use bank cash");
            if(save==null || cash==null || !save.isEnabled() || !cash.isEnabled()) throw new AssertionError("Missing enabled goal controls");
            cash.doClick(); save.doClick();
            if(submitted.get()==null || submitted.get().saved!=1000) throw new AssertionError("Bank cash goal interaction");
            JComboBox<?> plan=findType(panel.sectionView(GielinorIqPanel.Section.QUESTS),JComboBox.class);
            if(plan==null || plan.getItemCount()!=4) throw new AssertionError("Missing progression options");
            JButton questShortcut=find(panel,JButton.class,"Plan a quest");
            questShortcut.doClick();
            if(panel.selectedSection()!=GielinorIqPanel.Section.QUESTS) throw new AssertionError("Quest shortcut");
            plan.setSelectedIndex(1); layout(panel);
            if(!plan.isEnabled()) throw new AssertionError("Plan selector disabled on active profile");
            JCheckBox confirm=findButton(panel,"Confirmed manually");
            if(confirm==null || !confirm.isEnabled()) throw new AssertionError("No confirmation control");
            confirm.doClick();
            if(checked.get()==null || !checked.get().contains("ds2.0")) throw new AssertionError("Manual prerequisite callback");
            panel.showSection(GielinorIqPanel.Section.TOOLS);
            JCheckBox self=findButton(panel,"Self-sufficient"), members=findButton(panel,"Members");
            if(self==null || members==null || !self.isEnabled()) throw new AssertionError("Advice controls missing");
            members.doClick(); self.doClick(); layout(panel);
            ToolTabs adviceTabs=findType(panel.sectionView(GielinorIqPanel.Section.TOOLS),ToolTabs.class);
            if(adviceTabs==null || adviceTabs.indexOfTab("Resources")<0) throw new AssertionError("Missing resource tab");
            if(adviceTabs.indexOfTab("Wishlist")<0) throw new AssertionError("Missing Wishlist");
            adviceTabs.setSelectedIndex(adviceTabs.indexOfTab("Wishlist"));
            JButton toggle=find(panel,JButton.class,"Add to wishlist");
            if(toggle==null || !toggle.isEnabled()) throw new AssertionError("Wishlist control missing");
            toggle.doClick();
            if(!Integer.valueOf(1333).equals(wanted.get())) throw new AssertionError("Wishlist callback");
            layout(panel); paint(panel);
            for(GielinorIqPanel.Section section:GielinorIqPanel.Section.values()) {
                panel.showSection(section); layout(panel); paint(panel);
            }
            panel.showSection(GielinorIqPanel.Section.TOOLS);
            adviceTabs.setSelectedIndex(adviceTabs.indexOfTab("Resources")); layout(panel); paint(panel);
            panel.showSection(GielinorIqPanel.Section.ECONOMY); layout(panel); paint(panel);
            Container economy=panel.sectionView(GielinorIqPanel.Section.ECONOMY);
            ToolTabs economyTabs=findType(economy,ToolTabs.class);
            if(economyTabs==null || economyTabs.getTabCount()!=3 || !containsText(economy,"SELF-SUFFICIENT MODE"))
                throw new AssertionError("Economy tab does not hide market values in self mode");
            panel.showSection(GielinorIqPanel.Section.NEXT); layout(panel);paint(panel);
            if(args.length>1) {
                BufferedImage focusImage=new BufferedImage(225,650,BufferedImage.TYPE_INT_ARGB);
                Graphics2D fg=focusImage.createGraphics();panel.paint(fg);fg.dispose();
                try {javax.imageio.ImageIO.write(focusImage,"png",new java.io.File(args[1]));} catch(java.io.IOException e){throw new java.io.UncheckedIOException(e);}
            }
            Container focus=panel.sectionView(GielinorIqPanel.Section.NEXT);
            JComboBox<?> filter=findType(focus,JComboBox.class);
            JEditorPane focusView=findType(focus,JEditorPane.class);
            JButton adjust=find(focus,JButton.class,"Gear & resource settings");
            if(filter==null||focusView==null||adjust==null||!adjust.isEnabled()) throw new AssertionError("Missing Focus controls");
            if(!focusView.getText().contains("Market-based savings hidden") || focusView.getText().contains("Gross full-batch estimate")) throw new AssertionError("Self mode leaked market advice");
            filter.setSelectedItem(FocusPanel.Area.RESOURCES);layout(panel);paint(panel);
            if(!focusView.getText().contains("BANKED RESOURCE PLANS") || focusView.getText().contains("QUEST READINESS")) throw new AssertionError("Focus filter");
            adjust.doClick();
            if(panel.selectedSection()!=GielinorIqPanel.Section.TOOLS || adviceTabs.getSelectedIndex()!=1) throw new AssertionError("Focus resource navigation");
            self.doClick();
            panel.showSection(GielinorIqPanel.Section.ECONOMY); layout(panel); paint(panel);
            if(!containsText(economy,"Cash after allocated savings")) throw new AssertionError("Economy cash view absent");
            economyTabs.setSelectedIndex(1); layout(panel); paint(panel);
            if(!containsText(economy,"One observed day")) throw new AssertionError("Observed history missing");
            economyTabs.setSelectedIndex(2); layout(panel); paint(panel);
            if(!containsText(economy,"WISHLIST FUNDING")) throw new AssertionError("Funding view absent");
            JButton editWishlist=find(economy,JButton.class,"Edit wishlist");
            editWishlist.doClick();
            if(panel.selectedSection()!=GielinorIqPanel.Section.TOOLS || adviceTabs.getSelectedIndex()!=2) throw new AssertionError("Funding to wishlist");
            JButton toFunding=find(panel.sectionView(GielinorIqPanel.Section.TOOLS),JButton.class,"View funding in Economy");
            toFunding.doClick();
            if(panel.selectedSection()!=GielinorIqPanel.Section.ECONOMY || economyTabs.getSelectedIndex()!=2) throw new AssertionError("Wishlist to funding");
            economyTabs.setSelectedIndex(0);
            JButton editSavings=find(economy,JButton.class,"Set / edit savings goal"); editSavings.doClick();
            if(panel.selectedSection()!=GielinorIqPanel.Section.SAVINGS) throw new AssertionError("Economy to savings");
            find(panel,JButton.class,"Back to Economy").doClick();
            if(panel.selectedSection()!=GielinorIqPanel.Section.ECONOMY || economyTabs.getSelectedIndex()!=0) throw new AssertionError("Savings return");
            find(economy,JButton.class,"Plan skilling supplies").doClick();
            if(panel.selectedSection()!=GielinorIqPanel.Section.TOOLS || adviceTabs.getSelectedIndex()!=1) throw new AssertionError("Economy to resources");
            panel.showSection(GielinorIqPanel.Section.HOME);
            find(panel.sectionView(GielinorIqPanel.Section.HOME),JButton.class,"Review bank / spending").doClick();
            if(panel.selectedSection()!=GielinorIqPanel.Section.ECONOMY || economyTabs.getSelectedIndex()!=0) throw new AssertionError("Home to economy");
            panel.showSection(GielinorIqPanel.Section.HOME);
            find(panel.sectionView(GielinorIqPanel.Section.HOME),JButton.class,"Find my next goal").doClick();
            if(panel.selectedSection()!=GielinorIqPanel.Section.NEXT) throw new AssertionError("Home to priorities");
            panel.showSection(GielinorIqPanel.Section.HOME);
            find(panel.sectionView(GielinorIqPanel.Section.HOME),JButton.class,"Plan skilling supplies").doClick();
            if(panel.selectedSection()!=GielinorIqPanel.Section.TOOLS || adviceTabs.getSelectedIndex()!=1) throw new AssertionError("Home to resources");
            panel.showSection(GielinorIqPanel.Section.NEXT);
            filter.setSelectedItem(FocusPanel.Area.SAVINGS);
            if(!focusView.getText().contains("Example")) throw new AssertionError("Saved goal not reflected");
            panel.goalSaved(1,new Planner.Goal("<new goal>",2000,1000,500),"");
            if(!focusView.getText().contains("&lt;new goal&gt;")) throw new AssertionError("Goal change or HTML escaping");
            Map<String,QuestProgress.State> completed=new HashMap<>();
            for(QuestProgress.Entry e:RuneLiteSnapshotReader.questCatalog()) completed.put(e.key,QuestProgress.State.FINISHED);
            AccountData endgame=new AccountData(synthetic.name,new AccountData.Skills(1000,synthetic.levels,synthetic.xp),bank,Map.of(),Set.of(),synthetic.advisory,new QuestProgress(RuneLiteSnapshotReader.questCatalog(),completed),new AchievementProgress(Map.of("Ardougne/Easy",true),Map.of("Easy",12),1234,100,1500),true,Set.of(4587));
            panel.render(1,endgame,"");
            JEditorPane wishlistView=findType((Container)adviceTabs.getComponentAt(adviceTabs.indexOfTab("Wishlist")),JEditorPane.class);
            if(!plainText(wishlistView).contains("Dragon scimitar")) throw new AssertionError("Saved wishlist not rendered");
            JEditorPane home=findType(panel.sectionView(GielinorIqPanel.Section.HOME),JEditorPane.class);
            if(home==null) throw new AssertionError("Missing Home dashboard");
            String visible=plainText(home);
            if(!visible.contains("ACCOUNT INTELLIGENCE") || !visible.contains("1,234") || !visible.contains("100 / 1,500")) throw new AssertionError("Dashboard journal metrics missing: "+visible);
            panel.showSection(GielinorIqPanel.Section.QUESTS);
            plan.setSelectedIndex(0);
            if(confirm.isEnabled() || !containsText(panel,"No prerequisite checks needed") || !containsText(panel,"ENDGAME PROGRESSION")) throw new AssertionError("Completed quests still ask prerequisite questions");
            panel.showSection(GielinorIqPanel.Section.NEXT);
            filter.setSelectedItem(FocusPanel.Area.ENDGAME);
            if(!focusView.getText().contains("ENDGAME PROGRESSION")) throw new AssertionError("Endgame filter");
            panel.pause("Disconnected");
            if(containsText(economy,"Cash after allocated savings") || containsText(economy,"WISHLIST FUNDING") ||
                containsText(economy,"One observed day")) throw new AssertionError("Economy data leaked on pause");
            if(toggle.isEnabled() || adjust.isEnabled() || save.isEnabled() || focusView.getText().contains("new goal")) throw new AssertionError("Paused controls or goal leakage");
            if(plainText(home).contains("1,234") || plainText(home).contains("100 / 1,500") || containsText(panel,"Test player") || containsText(panel,"<new goal>") || containsText(panel,"Dragon scimitar")) throw new AssertionError("Paused account data visible");
            panel.render(1,synthetic,"");
            filter.setSelectedItem(FocusPanel.Area.SAVINGS);
            if(!focusView.getText().contains("&lt;new goal&gt;") || !save.isEnabled()) throw new AssertionError("Same account recovery");
            panel.setAccount(2,null);
            if(containsText(economy,"Cash after allocated savings") || containsText(economy,"WISHLIST FUNDING"))
                throw new AssertionError("Economy data leaked across accounts");
            if(containsText(panel,"Test player") || containsText(panel,"Dragon scimitar")) throw new AssertionError("Prior account data visible during load");
            if(focusView.getText().contains("new goal") || adjust.isEnabled()) throw new AssertionError("Focus retained prior account");
            panel.showOffline("Offline");
            if(filter.isEnabled() || adjust.isEnabled() || !focusView.getText().contains("Offline")) throw new AssertionError("Focus logout state");
            if(self.isEnabled() || confirm.isEnabled()) throw new AssertionError("Advice or confirmation enabled offline");
            if(plan.isEnabled()) throw new AssertionError("Plan selector active offline");
            if(save.isEnabled() || cash.isEnabled() || questShortcut.isEnabled() || editSavings.isEnabled() || editWishlist.isEnabled()) throw new AssertionError("Controls enabled when offline");
            // Observed membership is the default; manual override stays until the active account changes.
            panel.setAccount(3,null); panel.render(3,endgame,"");
            if(!members.isSelected()) throw new AssertionError("Membership world default");
            members.doClick(); panel.render(3,endgame,"");
            if(members.isSelected()) throw new AssertionError("Manual membership override lost");
            panel.showOffline("Offline");
            System.out.println("PASS: sidebar rendering, task navigation, direct economy links, savings, wishlist, resources, membership defaults, manual progression, Focus filters, account isolation and pause/logout control state");
        });
    }
    private static String plainText(JEditorPane pane) {
        try { return pane.getDocument().getText(0,pane.getDocument().getLength()).replaceAll("\\s+"," "); }
        catch(javax.swing.text.BadLocationException e) { throw new AssertionError(e); }
    }
    private static boolean containsText(Container p,String text) {
        for(Component c:p.getComponents()) {
            if(c instanceof JLabel && ((JLabel)c).getText()!=null && ((JLabel)c).getText().contains(text)) return true;
            if(c instanceof javax.swing.text.JTextComponent && ((javax.swing.text.JTextComponent)c).getText().contains(text)) return true;
            if(c instanceof Container && containsText((Container)c,text)) return true;
        }
        return false;
    }
    private static void paint(JComponent p) {
        BufferedImage image=new BufferedImage(p.getWidth(),p.getHeight(),BufferedImage.TYPE_INT_ARGB);
        Graphics2D g=image.createGraphics();p.paint(g);g.dispose();
    }
    private static void layout(Container p) { p.doLayout(); for(Component c:p.getComponents()) if(c instanceof Container) layout((Container)c); }
    private static <T extends Component> T findType(Container p,Class<T> type) {
        for(Component c:p.getComponents()) {
            if(type.isInstance(c)) return type.cast(c);
            if(c instanceof Container) { T match=findType((Container)c,type); if(match!=null) return match; }
        }
        return null;
    }
    private static JCheckBox findButton(Container p,String text) {
        for(Component c:p.getComponents()) {
            if(c instanceof JCheckBox && text.equals(((JCheckBox)c).getText())) return (JCheckBox)c;
            if(c instanceof Container) { JCheckBox match=findButton((Container)c,text); if(match!=null) return match; }
        }
        return null;
    }
    private static <T extends JButton> T find(Container p,Class<T> type,String text) {
        for(Component c:p.getComponents()) {
            if(type.isInstance(c) && text.equals(type.cast(c).getText())) return type.cast(c);
            if(c instanceof Container) { T match=find((Container)c,type,text); if(match!=null) return match; }
        }
        return null;
    }
}
