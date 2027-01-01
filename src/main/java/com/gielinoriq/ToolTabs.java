package com.gielinoriq;

import java.awt.*;
import java.util.*;
import javax.swing.*;
import javax.swing.event.*;

/** A narrow, single-row section selector; avoids Swing tabs wrapping at 225px. */
final class ToolTabs extends JPanel {
    private static final long serialVersionUID=1L;
    private final JPanel buttons=new JPanel(new GridLayout(1,0,2,0));
    private final CardLayout layout=new CardLayout();
    private final JPanel cards=new JPanel(layout);
    private final ButtonGroup group=new ButtonGroup();
    private final java.util.List<JToggleButton> choices=new ArrayList<>();
    private final java.util.List<JComponent> pages=new ArrayList<>();
    private final java.util.List<ChangeListener> listeners=new ArrayList<>();
    private int selected=-1;
    ToolTabs() {
        super(new BorderLayout(0,4));
        add(buttons,BorderLayout.NORTH);
        add(cards,BorderLayout.CENTER);
    }
    void addTab(String title,JComponent view) {
        int index=pages.size();
        JToggleButton button=new JToggleButton(title);
        button.setFont(new Font(Font.SANS_SERIF,Font.BOLD,10));
        button.setMargin(new Insets(4,1,4,1));
        button.setContentAreaFilled(false);
        button.setOpaque(true);
        button.setForeground(new Color(230,231,234));
        button.setBackground(new Color(47,49,54));
        button.setToolTipText(title);
        button.addActionListener(e->setSelectedIndex(index));
        choices.add(button); group.add(button);buttons.add(button);
        pages.add(view);cards.add(view,Integer.toString(index));
        if(selected<0) setSelectedIndex(0);
    }
    void setSelectedIndex(int index) {
        if(index<0 || index>=pages.size()) throw new IllegalArgumentException("Invalid tool page");
        choices.get(index).setSelected(true);
        for(int i=0;i<choices.size();i++) {
            boolean active=i==index;
            choices.get(i).setForeground(active?new Color(224,184,109):new Color(230,231,234));
            choices.get(i).setBackground(active?new Color(64,57,43):new Color(47,49,54));
        }
        layout.show(cards,Integer.toString(index));
        if(selected==index) return;
        selected=index;
        for(ChangeListener listener:listeners) listener.stateChanged(new ChangeEvent(this));
    }
    int getSelectedIndex() { return selected; }
    int getTabCount() { return pages.size(); }
    int indexOfTab(String title) {
        for(int i=0;i<choices.size();i++) if(choices.get(i).getText().equals(title)) return i;
        return -1;
    }
    JComponent getComponentAt(int index) { return pages.get(index); }
    void addChangeListener(ChangeListener listener) { listeners.add(listener); }
}
