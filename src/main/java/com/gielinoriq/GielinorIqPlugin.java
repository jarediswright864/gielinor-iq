package com.gielinoriq;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.concurrent.ScheduledExecutorService;
import java.util.*;
import javax.inject.Inject;
import javax.swing.SwingUtilities;
import net.runelite.api.*;
import net.runelite.api.events.GameTick;
import net.runelite.api.events.GameStateChanged;
import net.runelite.api.events.ItemContainerChanged;
import net.runelite.api.widgets.Widget;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.gameval.InventoryID;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.game.ItemManager;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.ui.ClientToolbar;
import net.runelite.client.ui.NavigationButton;

@PluginDescriptor(name="Gielinor IQ", internalName="gielinor-iq", description="Local account insights and personalized progression planning", tags={"account","skills","bank","goals"}, enabledByDefault=false)
public class GielinorIqPlugin extends Plugin {
    @Inject private Client client;
    @Inject private ItemManager itemManager;
    @Inject private ClientThread clientThread;
    @Inject private ClientToolbar toolbar;
    @Inject private ScheduledExecutorService executor;
    private GielinorIqPanel panel;
    private NavigationButton button;
    private ProfileRepository repository;
    private RuneLiteSnapshotReader reader;
    private Long account;
    private AccountData.Bank bank;
    private Planner.Goal goal;
    private AccountData.Skills skills;
    private Set<String> confirmations=Set.of();
    private AccountData.Advisory advisory;
    private boolean profileReady, skillDirty;
    private long generation;
    private final Map<String,Integer> baseline=new HashMap<>();
    private boolean bankDirty=true, bankWasOpen, storageWritable;
    private int ticks;
    private volatile boolean active;
    private String storageWarning="";

    @Override protected void startUp() throws java.io.IOException {
        reader=new RuneLiteSnapshotReader(client,itemManager);
        if(repository==null) repository=new ProfileRepository(new AccountStore(new RuneLiteProfileStorage(getPluginDirectory())),executor);
        panel=new GielinorIqPanel(this::requestGoal,this::requestConfirmations);
        button=NavigationButton.builder().tooltip("Gielinor IQ").priority(8).icon(icon()).panel(panel).build();
        active=true;
        toolbar.addNavigation(button);
    }

    @Override protected void shutDown() {
        active=false;
        if(button!=null) toolbar.removeNavigation(button);
        clientThread.invoke(() -> { flushAndClear(); });
    }

    @Subscribe public void onGameStateChanged(GameStateChanged event) {
        if(event.getGameState()==GameState.LOGIN_SCREEN || event.getGameState()==GameState.LOGIN_SCREEN_AUTHENTICATOR) {
            flushAndClear();
            post(() -> panel.showOffline("Log in to view your account."));
        } else if(event.getGameState()!=GameState.LOGGED_IN) {
            post(() -> panel.pause("Waiting for game connection..."));
        }
    }

    @Subscribe public void onItemContainerChanged(ItemContainerChanged event) {
        if(event.getContainerId()==InventoryID.BANK) bankDirty=true;
    }

    @Subscribe public void onGameTick(GameTick event) {
        if(!active || client.getGameState()!=GameState.LOGGED_IN || client.getLocalPlayer()==null) return;
        // Do not mix temporary game modes into a main-game account snapshot.
        if(reader.temporaryWorld()) {
            if(account!=null) flushAndClear();
            post(() -> panel.showOffline("Temporary world mode: tracking paused."));
            return;
        }
        long hash=client.getAccountHash();
        if(hash==0 || hash==-1) {
            if(account!=null) flushAndClear();
            post(() -> panel.showOffline("Waiting for account identification."));
            return;
        }
        if(!Objects.equals(account,hash)) {
            flushAndClear(); account=hash;
            long token=generation;
            post(() -> panel.showOffline("Loading your saved profile..."));
            repository.load(hash).whenComplete((saved,error) -> clientThread.invokeLater(() -> {
                if(!active || generation!=token || !Objects.equals(account,hash)) return;
                storageWritable=error==null;
                if(error==null) { bank=saved.bank; goal=saved.goal; skills=saved.skills; confirmations=saved.confirmations; }
                else storageWarning="Saved data could not be read; persistence disabled to protect your existing file.";
                profileReady=true;
                Planner.Goal loaded=goal; Set<String> confirmed=confirmations; post(() -> panel.setAccount(hash,loaded,confirmed));
            }));
        }
        if(!profileReady) return;
        AccountData.Skills observed=reader.skills();
        if(observed==null) return;
        if(!observed.sameValues(skills)) { skills=observed; skillDirty=true; }
        Map<String,Integer> gained=new LinkedHashMap<>();
        for(Map.Entry<String,Integer> e:observed.xp.entrySet()) {
            baseline.putIfAbsent(e.getKey(),e.getValue());
            gained.put(e.getKey(),Math.max(0,e.getValue()-baseline.get(e.getKey())));
        }
        Widget bankWidget=client.getWidget(InterfaceID.Bankmain.ITEMS_CONTAINER);
        boolean open=bankWidget!=null && !bankWidget.isHidden();
        if(open && (bankDirty || !bankWasOpen || ticks%25==0)) {
            ItemContainer container=client.getItemContainer(InventoryID.BANK);
            if(container!=null) {
                AccountData.Bank newBank=reader.bank(container);
                if(!bankWasOpen || !sameBank(bank,newBank)) { bank=newBank; persist(); }
                bankDirty=false;
            }
        }
        bankWasOpen=open;
        if(skillDirty && ticks%50==0) persist();
        if(advisory==null || ticks%10==0) advisory=reader.advisory(advisory,ticks%50==0);
        ticks++;
        AccountData data=new AccountData(client.getLocalPlayer().getName(),skills,bank,gained,confirmations,advisory);
        long current=hash; String warning=storageWarning;
        post(() -> panel.render(current,data,warning));
    }

    private boolean sameBank(AccountData.Bank a,AccountData.Bank b) {
        if(a==null || a.items.size()!=b.items.size()) return false;
        for(int i=0;i<a.items.size();i++) {
            AccountData.Stack x=a.items.get(i),y=b.items.get(i);
            if(x.id!=y.id || x.price!=y.price || x.quantity!=y.quantity) return false;
        }
        return true;
    }

    private void requestGoal(long expected, Planner.Goal value) {
        clientThread.invoke(() -> {
            if(!active || !Objects.equals(account,expected) || !profileReady) return;
            if(client.getGameState()!=GameState.LOGGED_IN || client.getAccountHash()!=expected || reader.temporaryWorld()) {
                post(() -> panel.goalRejected(expected));
                return;
            }
            goal=value; persist();
            String warning=storageWarning;
            post(() -> panel.goalSaved(expected,value,warning));
        });
    }

    private void requestConfirmations(long expected,Set<String> selection) {
        clientThread.invoke(() -> {
            if(!active || !Objects.equals(account,expected) || !profileReady ||
                client.getGameState()!=GameState.LOGGED_IN || client.getAccountHash()!=expected || reader.temporaryWorld()) return;
            confirmations=Progression.validConfirmations(selection);
            persist();
        });
    }

    private void persist() {
        if(!storageWritable || account==null || !profileReady) return;
        final long id=account, token=generation;
        AccountStore.Saved copy=new AccountStore.Saved(bank,goal,skills,confirmations);
        skillDirty=false;
        repository.save(id,copy).whenComplete((ignored,error) -> clientThread.invokeLater(() -> {
            if(!active || generation!=token || !Objects.equals(account,id)) return;
            if(error!=null) {
                storageWarning="Could not save locally. Changes are available for this session only.";
                skillDirty=true;
            } else storageWarning="";
        }));
    }

    private void flushAndClear() {
        if(skillDirty) persist();
        generation++;
        account=null; bank=null; goal=null; skills=null; confirmations=Set.of(); advisory=null; profileReady=false; skillDirty=false;
        baseline.clear(); bankDirty=true; bankWasOpen=false; ticks=0; storageWarning=""; storageWritable=false;
    }

    private void post(Runnable action) {
        GielinorIqPanel recipient=panel;
        SwingUtilities.invokeLater(() -> { if(active && panel==recipient) action.run(); });
    }

    static BufferedImage icon() {
        BufferedImage image=new BufferedImage(24,24,BufferedImage.TYPE_INT_ARGB);
        Graphics2D g=image.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(new Color(220,178,93)); g.setStroke(new BasicStroke(2f));
        g.drawOval(3,3,18,18); g.drawLine(12,1,12,5); g.drawLine(12,19,12,23);
        g.drawLine(1,12,5,12); g.drawLine(19,12,23,12);
        g.fillPolygon(new int[]{16,10,8,14},new int[]{7,10,17,14},4);
        g.dispose(); return image;
    }
}
