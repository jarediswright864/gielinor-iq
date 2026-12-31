package com.gielinoriq;

import java.util.*;

/** Bounded immutable ledger of actual bank observations, one latest sample per UTC day. */
final class BankHistory {
    static final int LIMIT=90;
    static final BankHistory EMPTY=new BankHistory(List.of());
    static final class Point {
        final long time,total,cash;
        final int items,unpriced;
        Point(long time,long total,long cash,int items,int unpriced) {
            if(time<=0 || total<0 || cash<0 || cash>total || items<0 || items>10000 ||
                unpriced<0 || unpriced>items) throw new IllegalArgumentException("Invalid bank history point");
            this.time=time; this.total=total; this.cash=cash; this.items=items; this.unpriced=unpriced;
        }
        static Point of(AccountData.Bank bank) {
            return new Point(bank.updated,bank.total,bank.cash,bank.items.size(),bank.unpriced);
        }
        long day() { return Math.floorDiv(time,86_400_000L); }
    }
    final List<Point> points;
    BankHistory(List<Point> points) {
        if(points.size()>LIMIT) throw new IllegalArgumentException("Too many bank history points");
        long previous=-1;
        for(Point point:points) {
            if(point.day()<=previous) throw new IllegalArgumentException("Unordered or duplicate history day");
            previous=point.day();
        }
        this.points=List.copyOf(points);
    }
    static BankHistory fromBank(AccountData.Bank bank) {
        return bank==null?EMPTY:new BankHistory(List.of(Point.of(bank)));
    }
    boolean newDay(AccountData.Bank bank) {
        return points.isEmpty() || Point.of(bank).day()>points.get(points.size()-1).day();
    }
    BankHistory observe(AccountData.Bank bank) {
        Point point=Point.of(bank);
        List<Point> copy=new ArrayList<>(points);
        if(!copy.isEmpty()) {
            Point last=copy.get(copy.size()-1);
            // Clock rollback must not overwrite a later observation.
            if(point.time<last.time) return this;
            if(point.day()==last.day()) {
                if(last.total==point.total && last.cash==point.cash && last.items==point.items &&
                    last.unpriced==point.unpriced) {
                    if(last.time==point.time) return this;
                }
                copy.remove(copy.size()-1);
            }
        }
        copy.add(point);
        if(copy.size()>LIMIT) copy.remove(0);
        return new BankHistory(copy);
    }
    List<Point> recent(int observedDays) {
        if(observedDays<1 || observedDays>LIMIT) throw new IllegalArgumentException("Invalid history range");
        return points.subList(Math.max(0,points.size()-observedDays),points.size());
    }
}
