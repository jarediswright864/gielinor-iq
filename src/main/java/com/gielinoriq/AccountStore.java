package com.gielinoriq;

import java.io.IOException;
import java.io.StringReader;
import java.io.StringWriter;
import java.util.*;

/** Local-only storage. Each account has a separate file in the plugin data directory. */
final class AccountStore {
    interface Storage {
        String read(String filename) throws IOException;
        void write(String filename,String contents) throws IOException;
    }
    static final int MAX_PROFILE_CHARS=2_000_000;
    private final Storage storage;
    AccountStore(Storage storage) { this.storage=Objects.requireNonNull(storage); }
    static final class Saved {
        final AccountData.Bank bank;
        final Planner.Goal goal;
        final AccountData.Skills skills;
        final Set<String> confirmations;
        final Set<Integer> wishlist;
        final BankHistory history;
        Saved(AccountData.Bank bank, Planner.Goal goal, AccountData.Skills skills) { this(bank,goal,skills,Set.of()); }
        Saved(AccountData.Bank bank, Planner.Goal goal, AccountData.Skills skills,Set<String> confirmations) {
            this(bank,goal,skills,confirmations,Set.of());
        }
        Saved(AccountData.Bank bank, Planner.Goal goal, AccountData.Skills skills,Set<String> confirmations,Set<Integer> wishlist) {
            this(bank,goal,skills,confirmations,wishlist,BankHistory.fromBank(bank));
        }
        Saved(AccountData.Bank bank, Planner.Goal goal, AccountData.Skills skills,Set<String> confirmations,Set<Integer> wishlist,BankHistory history) {
            this.history=Objects.requireNonNull(history);
            this.wishlist=GearPlanner.validWishlist(wishlist);
            this.bank=bank; this.goal=goal; this.skills=skills; this.confirmations=Progression.validConfirmations(confirmations);
        }
    }
    private String filename(long account) { return Long.toUnsignedString(account,16)+".properties"; }
    Saved load(long account) throws IOException {
        String contents=storage.read(filename(account));
        if(contents==null) return new Saved(null,null,null);
        if(contents.length()>MAX_PROFILE_CHARS) throw new IOException("Profile too large");
        Properties p=new Properties();
        try (StringReader reader=new StringReader(contents)) { p.load(reader); }
        catch(IllegalArgumentException e) { throw new IOException("Invalid properties file",e); }
        if (!"1".equals(p.getProperty("schema")) && !"2".equals(p.getProperty("schema")) && !"3".equals(p.getProperty("schema")) && !"4".equals(p.getProperty("schema"))) throw new IOException("Unsupported account file schema");
        try {
            int count=Integer.parseInt(p.getProperty("bank.count","0"));
            if (count<0 || count>10000) throw new IllegalArgumentException("Invalid bank length");
            List<AccountData.Stack> items=new ArrayList<>();
            Set<Integer> ids=new HashSet<>();
            for (int i=0;i<count;i++) {
                String prefix="bank."+i+".";
                int id=Integer.parseInt(p.getProperty(prefix+"id"));
                long qty=Long.parseLong(p.getProperty(prefix+"qty")), price=Long.parseLong(p.getProperty(prefix+"price"));
                String name=p.getProperty(prefix+"name");
                if(id<=0 || !ids.add(id) || qty<=0 || price<0 || name==null || name.isBlank() || name.length()>256) throw new IllegalArgumentException("Invalid bank item");
                items.add(new AccountData.Stack(id,name,qty,price));
            }
            long time=Long.parseLong(p.getProperty("bank.time","0"));
            if(time<0 || (time==0 && count>0)) throw new IllegalArgumentException("Invalid bank timestamp");
            AccountData.Bank bank=time>0 ? new AccountData.Bank(time,items) : null;
            Planner.Goal goal=p.containsKey("goal.name") ? new Planner.Goal(p.getProperty("goal.name"),Long.parseLong(p.getProperty("goal.target")),Long.parseLong(p.getProperty("goal.saved")),Long.parseLong(p.getProperty("goal.rate"))) : null;
            AccountData.Skills skills=null;
            if(p.containsKey("skills.time")) {
                Map<String,Integer> levels=new LinkedHashMap<>(), xp=new LinkedHashMap<>();
                int skillCount=Integer.parseInt(p.getProperty("skills.count"));
                if(skillCount<1 || skillCount>100) throw new IllegalArgumentException("Invalid skill count");
                for(int i=0;i<skillCount;i++) {
                    String k="skills."+i+".", name=p.getProperty(k+"name");
                    if(name==null || levels.containsKey(name)) throw new IllegalArgumentException("Invalid skill key");
                    levels.put(name,Integer.parseInt(p.getProperty(k+"level")));
                    xp.put(name,Integer.parseInt(p.getProperty(k+"xp")));
                }
                skills=new AccountData.Skills(Long.parseLong(p.getProperty("skills.time")),levels,xp);
            }
            Set<String> confirmations=new HashSet<>();
            String list=p.getProperty("progression.confirmed","");
            if(list.length()>4096) throw new IllegalArgumentException("Too many checklist entries");
            if(!list.isEmpty()) confirmations.addAll(Arrays.asList(list.split(",")));
            Set<Integer> wishlist=new HashSet<>();
            String wanted=p.getProperty("gear.wishlist","");
            if(wanted.length()>4096) throw new IllegalArgumentException("Too many wishlist items");
            if(!wanted.isEmpty()) for(String id:wanted.split(",")) wishlist.add(Integer.parseInt(id));
            // Older profiles contain exactly one actual bank observation, not a historical series.
            BankHistory history=BankHistory.fromBank(bank);
            if("4".equals(p.getProperty("schema"))) {
                int historyCount=Integer.parseInt(p.getProperty("history.count"));
                if(historyCount<0 || historyCount>BankHistory.LIMIT) throw new IllegalArgumentException("Invalid history length");
                List<BankHistory.Point> points=new ArrayList<>();
                for(int i=0;i<historyCount;i++) {
                    String k="history."+i+".";
                    points.add(new BankHistory.Point(Long.parseLong(p.getProperty(k+"time")),
                        Long.parseLong(p.getProperty(k+"total")),Long.parseLong(p.getProperty(k+"cash")),
                        Integer.parseInt(p.getProperty(k+"items")),Integer.parseInt(p.getProperty(k+"unpriced"))));
                }
                history=new BankHistory(points);
                if(bank==null && historyCount>0 || bank!=null && historyCount==0)
                    throw new IllegalArgumentException("Inconsistent bank history");
            }
            return new Saved(bank,goal,skills,confirmations,wishlist,history);
        } catch (RuntimeException e) { throw new IOException("Invalid account data",e); }
    }
    void save(long account, Saved saved) throws IOException {
        Properties p=new Properties(); p.setProperty("schema","4");
        p.setProperty("history.count",Integer.toString(saved.history.points.size()));
        for(int i=0;i<saved.history.points.size();i++) {
            BankHistory.Point point=saved.history.points.get(i); String k="history."+i+".";
            p.setProperty(k+"time",Long.toString(point.time)); p.setProperty(k+"total",Long.toString(point.total));
            p.setProperty(k+"cash",Long.toString(point.cash)); p.setProperty(k+"items",Integer.toString(point.items));
            p.setProperty(k+"unpriced",Integer.toString(point.unpriced));
        }
        p.setProperty("progression.confirmed",String.join(",",saved.confirmations));
        p.setProperty("gear.wishlist",saved.wishlist.stream().map(String::valueOf).collect(java.util.stream.Collectors.joining(",")));
        if(saved.bank!=null) {
            p.setProperty("bank.time",Long.toString(saved.bank.updated));
            p.setProperty("bank.count",Integer.toString(saved.bank.items.size()));
            for(int i=0;i<saved.bank.items.size();i++) {
                AccountData.Stack s=saved.bank.items.get(i); String k="bank."+i+".";
                p.setProperty(k+"id",Integer.toString(s.id)); p.setProperty(k+"name",s.name);
                p.setProperty(k+"qty",Long.toString(s.quantity)); p.setProperty(k+"price",Long.toString(s.price));
            }
        }
        if(saved.skills!=null) {
            p.setProperty("skills.time",Long.toString(saved.skills.updated));
            p.setProperty("skills.count",Integer.toString(saved.skills.levels.size()));
            int i=0;
            for(String skill:saved.skills.levels.keySet()) {
                String k="skills."+i+++".";
                p.setProperty(k+"name",skill);
                p.setProperty(k+"level",Integer.toString(saved.skills.levels.get(skill)));
                p.setProperty(k+"xp",Integer.toString(saved.skills.xp.get(skill)));
            }
        }
        if(saved.goal!=null) {
            p.setProperty("goal.name",saved.goal.name); p.setProperty("goal.target",Long.toString(saved.goal.target));
            p.setProperty("goal.saved",Long.toString(saved.goal.saved)); p.setProperty("goal.rate",Long.toString(saved.goal.perHour));
        }
        StringWriter writer=new StringWriter();
        p.store(writer,"Gielinor IQ local data");
        String contents=writer.toString();
        if(contents.length()>MAX_PROFILE_CHARS) throw new IOException("Profile too large");
        storage.write(filename(account),contents);
    }
}
