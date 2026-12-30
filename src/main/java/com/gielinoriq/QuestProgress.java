package com.gielinoriq;

import java.util.*;
import java.util.function.Function;

/** Session-only quest journal observations. Unknown is never treated as incomplete. */
final class QuestProgress {
    enum State { UNKNOWN, NOT_STARTED, IN_PROGRESS, FINISHED }
    static final class Entry {
        final String key, name;
        Entry(String key,String name) { this.key=key; this.name=name; }
    }
    static final QuestProgress EMPTY=new QuestProgress(List.of(),Map.of());
    final List<Entry> catalog;
    final Map<String,State> states;
    QuestProgress(List<Entry> catalog,Map<String,State> states) {
        this.catalog=List.copyOf(catalog); this.states=Map.copyOf(states);
    }
    State state(String key) { return key==null?State.UNKNOWN:states.getOrDefault(key,State.UNKNOWN); }
    long count(State state) { return catalog.stream().filter(e->state(e.key)==state).count(); }
    boolean allFinished() { return !catalog.isEmpty() && count(State.FINISHED)==catalog.size(); }
    /** Bounded client-thread scan; publish only once a complete pass has been attempted. */
    static final class Scanner {
        private final List<Entry> catalog;
        private final Map<String,State> pending=new HashMap<>();
        private QuestProgress snapshot=EMPTY;
        private int cursor, wait=3;
        Scanner(List<Entry> catalog) { this.catalog=List.copyOf(catalog); }
        QuestProgress tick(Function<String,State> read) {
            if(wait>0) { wait--; return snapshot; }
            for(int n=0;n<8 && cursor<catalog.size();n++,cursor++) {
                String key=catalog.get(cursor).key;
                State state=read.apply(key);
                pending.put(key,state==null?State.UNKNOWN:state);
            }
            if(cursor==catalog.size()) {
                snapshot=new QuestProgress(catalog,pending);
                pending.clear(); cursor=0; wait=100;
            }
            return snapshot;
        }
        void reset() { pending.clear(); snapshot=EMPTY; cursor=0; wait=3; }
    }
}
