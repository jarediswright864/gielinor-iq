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

@PluginDescriptor(name="Gielinor IQ", internalName="gielinor-iq", description="Local account insights and personalized progression planning", tags={"account","skills","bank","goals"})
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
    private QuestProgress.Scanner questScanner;
    private AchievementProgress achievements=AchievementProgress.EMPTY;
    private int achievementWait=3;
    private String lastWorldPause="";
    private Long account;
    private AccountData.Bank bank;
    private BankHistory history=BankHistory.EMPTY;
    private Planner.Goal goal;
    private AccountData.Skills skills;
    private Set<String> confirmations=Set.of();
    private Set<Integer> wishlist=Set.of();
    private AccountData.Advisory advisory;
    private boolean profileReady, dataDirty, saveInFlight;
    private final LatestUiUpdate latestRender=new LatestUiUpdate(SwingUtilities::invokeLater);
    private boolean unavailableShown;
    private volatile long generation;
    private final Map<String,Integer> baseline=new HashMap<>();
    private boolean bankDirty=true, bankWasOpen, storageWritable;
    private int ticks;
    private volatile boolean active;
    private String storageWarning="";

    @Override protected void startUp() throws java.io.IOException {
        reader=new RuneLiteSnapshotReader(client,itemManager);
        questScanner=new QuestProgress.Scanner(RuneLiteSnapshotReader.questCatalog());
        if(repository==null) repository=new ProfileRepository(new AccountStore(new RuneLiteProfileStorage(getPluginDirectory())),executor);
        panel=new GielinorIqPanel(this::requestGoal,this::requestConfirmations,this::toggleWishlist);
        button=NavigationButton.builder().tooltip("Gielinor IQ").priority(8).icon(icon()).panel(panel).build();
        active=true;
        toolbar.addNavigation(button);
    }

    @Override protected void shutDown() {
        active=false;
        latestRender.clear();
        if(button!=null) toolbar.removeNavigation(button);
        clientThread.invoke(() -> { flushAndClear(); });
    }

    @Subscribe public void onGameStateChanged(GameStateChanged event) {
        if(!active) return;
        if(event.getGameState()==GameState.LOGIN_SCREEN || event.getGameState()==GameState.LOGIN_SCREEN_AUTHENTICATOR) {
            flushAndClear();
            post(() -> panel.showOffline("Log in to view your account."));
        } else if(event.getGameState()!=GameState.LOGGED_IN) {
            questScanner.reset(); resetAchievements();
            latestRender.clear();
            post(() -> panel.pause("Waiting for game connection..."));
        }
    }

    @Subscribe public void onItemContainerChanged(ItemContainerChanged event) {
        if(event.getContainerId()==InventoryID.BANK) bankDirty=true;
    }

    @Subscribe public void onGameTick(GameTick event) {
        if(!active || client.getGameState()!=GameState.LOGGED_IN) return;
        if(client.getLocalPlayer()==null) {
            questScanner.reset(); resetAchievements();
            if(!unavailableShown) { latestRender.clear(); post(() -> panel.pause("Waiting for account data.")); unavailableShown=true; }
            return;
        }
        // Do not mix temporary game modes into a main-game account snapshot.
        String pause=reader.worldPauseReason();
        if(pause!=null) {
            if(account!=null) flushAndClear();
            if(!unavailableShown || !pause.equals(lastWorldPause)) { post(() -> panel.showOffline(pause)); unavailableShown=true; lastWorldPause=pause; }
            return;
        }
        long hash=client.getAccountHash();
        if(hash==0 || hash==-1) {
            if(account!=null) flushAndClear();
            if(!unavailableShown) { post(() -> panel.showOffline("Waiting for account identification.")); unavailableShown=true; }
            return;
        }
        unavailableShown=false;
        if(!Objects.equals(account,hash)) {
            flushAndClear(); account=hash;
            long token=generation;
            post(() -> panel.showOffline("Loading your saved profile..."));
            repository.load(hash).whenComplete((saved,error) -> clientThread.invokeLater(() -> {
                if(!active || generation!=token || !Objects.equals(account,hash)) return;
                storageWritable=error==null;
                if(error==null) { bank=saved.bank; goal=saved.goal; skills=saved.skills; confirmations=saved.confirmations; wishlist=saved.wishlist; history=saved.history; }
                else storageWarning="Saved data could not be read; persistence disabled to protect your existing file.";
                profileReady=true;
                Planner.Goal loaded=goal; Set<String> confirmed=confirmations; post(() -> panel.setAccount(hash,loaded,confirmed));
            }));
        }
        if(!profileReady) return;
        AccountData.Skills observed=reader.skills();
        if(observed==null) { questScanner.reset(); resetAchievements(); latestRender.clear(); post(() -> panel.pause("Waiting for valid skill data.")); return; }
        if(!observed.sameValues(skills)) { skills=observed; dataDirty=true; }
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
                if(!bankWasOpen || !sameBank(bank,newBank) || history.newDay(newBank)) {
                    bank=newBank; history=history.observe(newBank); dataDirty=true;
                }
                bankDirty=false;
            }
        }
        bankWasOpen=open;
        if(dataDirty && ticks%10==0) persist(false);
        if(advisory==null || ticks%10==0) advisory=reader.advisory(advisory,ticks%50==0);
        boolean membersWorld=reader.membersWorld();
        if(!membersWorld) resetAchievements();
        else if(achievementWait>0) achievementWait--;
        else { achievements=reader.achievements(); achievementWait=49; }
        ticks++;
        QuestProgress quests=questScanner.tick(reader::questState);
        AccountData data=new AccountData(client.getLocalPlayer().getName(),skills,bank,gained,confirmations,advisory,quests,achievements,membersWorld,wishlist,history);
        long current=hash, token=generation; String warning=saveStatus();
        GielinorIqPanel recipient=panel;
        latestRender.offer(() -> { if(active && panel==recipient && generation==token) recipient.render(current,data,warning); });
    }

    private void resetAchievements() { achievements=AchievementProgress.EMPTY; achievementWait=3; }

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
            goal=value; dataDirty=true; persist(false);
            String warning=saveStatus();
            post(() -> panel.goalSaved(expected,value,warning));
        });
    }

    private void requestConfirmations(long expected,Set<String> selection) {
        clientThread.invoke(() -> {
            if(!active || !Objects.equals(account,expected) || !profileReady ||
                client.getGameState()!=GameState.LOGGED_IN || client.getAccountHash()!=expected || reader.temporaryWorld()) return;
            confirmations=Progression.validConfirmations(selection);
            dataDirty=true; persist(false);
        });
    }

    private void toggleWishlist(long expected,Integer item) {
        clientThread.invoke(() -> {
            if(!active || !Objects.equals(account,expected) || !profileReady ||
                client.getGameState()!=GameState.LOGGED_IN || client.getAccountHash()!=expected || reader.temporaryWorld()) return;
            Set<Integer> values=new HashSet<>(wishlist);
            if(!values.remove(item)) values.add(item);
            wishlist=GearPlanner.validWishlist(values);
            dataDirty=true; persist(false);
        });
    }

    private String saveStatus() {
        if(!storageWarning.isEmpty()) return storageWarning;
        return dataDirty || saveInFlight ? "Local changes awaiting save." : "";
    }

    private void persist(boolean finalFlush) {
        if(!storageWritable || account==null || !profileReady || (saveInFlight && !finalFlush)) return;
        final long id=account, token=generation;
        AccountStore.Saved copy=new AccountStore.Saved(bank,goal,skills,confirmations,wishlist,history);
        dataDirty=false; saveInFlight=true;
        repository.save(id,copy).whenComplete((ignored,error) -> clientThread.invokeLater(() -> {
            if(!active || generation!=token || !Objects.equals(account,id)) return;
            saveInFlight=false;
            if(error!=null) {
                storageWarning="Could not save locally. Changes are available for this session only.";
                dataDirty=true;
            } else storageWarning="";
        }));
    }

    private void flushAndClear() {
        if(dataDirty) persist(true);
        latestRender.clear();
        generation++;
        account=null; bank=null; history=BankHistory.EMPTY; goal=null; skills=null; confirmations=Set.of(); wishlist=Set.of(); advisory=null; profileReady=false; dataDirty=false; saveInFlight=false; unavailableShown=false;
        if(questScanner!=null) questScanner.reset();
        resetAchievements(); lastWorldPause="";
        baseline.clear(); bankDirty=true; bankWasOpen=false; ticks=0; storageWarning=""; storageWritable=false;
    }

    private void post(Runnable action) {
        GielinorIqPanel recipient=panel; long token=generation;
        SwingUtilities.invokeLater(() -> { if(active && panel==recipient && generation==token) action.run(); });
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
