package com.gielinoriq;

import java.util.*;

/** Budget and resource calculations using local cached estimates and user-entered quantities. */
final class EconomyAdvisor {
    private EconomyAdvisor() {}
    static final class Material {
        final int id,quantity;
        final String name;
        Material(int id,String name,int quantity) { this.id=id; this.name=name; this.quantity=quantity; }
    }
    static final class Recipe {
        final String name,skill,note;
        final int level;
        final Material output;
        final List<Material> inputs;
        Recipe(String name,String skill,int level,String note,Material output,Material... inputs) {
            this.name=name;this.skill=skill;this.level=level;this.note=note;this.output=output;this.inputs=List.of(inputs);
        }
        @Override public String toString() { return name; }
    }
    static final List<Recipe> RECIPES=List.of(
        new Recipe("Unstrung maple longbows","FLETCHING",55,"Members; knife required",
            new Material(62,"Maple longbow (u)",1),new Material(1517,"Maple logs",1)),
        new Recipe("Unstrung yew longbows","FLETCHING",70,"Members; knife required",
            new Material(66,"Yew longbow (u)",1),new Material(1515,"Yew logs",1)),
        new Recipe("Ruby bracelets","CRAFTING",42,"Members; bracelet mould and furnace required",
            new Material(11085,"Ruby bracelet",1),new Material(2357,"Gold bar",1),new Material(1603,"Ruby",1))
    );
    static final class Need {
        final Material material;
        final long required;
        final Long inBank;
        Need(Material material,long required,Long inBank) { this.material=material;this.required=required;this.inBank=inBank; }
        Long missing() { return inBank==null?null:Math.max(0,required-inBank); }
    }
    static final class Estimate {
        final Recipe recipe;
        final int quantity;
        final Integer level;
        final List<Need> needs;
        final Long inputCost,outputValue,net,missingCost;
        final boolean members;
        Estimate(Recipe recipe,int quantity,Integer level,List<Need> needs,Long inputCost,Long outputValue,Long missingCost,boolean members) {
            this.recipe=recipe; this.quantity=quantity; this.level=level; this.needs=List.copyOf(needs);
            this.inputCost=inputCost; this.outputValue=outputValue; this.missingCost=missingCost; this.members=members;
            this.net=inputCost==null||outputValue==null?null:outputValue-inputCost;
        }
        boolean skillMet() { return level!=null && level>=recipe.level; }
    }
    static Estimate estimate(Recipe recipe,int quantity,Map<String,Integer> levels,AccountData.Bank bank,Map<Integer,Long> prices,boolean members) {
        if(quantity<1 || quantity>100_000) throw new IllegalArgumentException("Batch must be 1–100,000");
        List<Need> needs=new ArrayList<>();
        Map<Integer,Long> quantities=new HashMap<>();
        if(bank!=null) for(AccountData.Stack item:bank.items) quantities.merge(item.id,item.quantity,Planner::safeAdd);
        long input=0,missingCost=0; boolean complete=true,missingKnown=bank!=null;
        for(Material material:recipe.inputs) {
            long required=(long)quantity*material.quantity;
            needs.add(new Need(material,required,bank==null?null:quantities.getOrDefault(material.id,0L)));
            Long price=prices.get(material.id);
            if(price==null||price<=0) complete=false;
            else input=Planner.safeAdd(input,Planner.safeMultiply(required,price));
            if(bank!=null) {
                long missing=Math.max(0,required-quantities.getOrDefault(material.id,0L));
                if(missing>0) {
                    if(price==null||price<=0) missingKnown=false;
                    else missingCost=Planner.safeAdd(missingCost,Planner.safeMultiply(missing,price));
                }
            }
        }
        Long sale=prices.get(recipe.output.id);
        return new Estimate(recipe,quantity,levels.get(recipe.skill),needs,complete?input:null,
            sale==null||sale<=0?null:Planner.safeMultiply(sale,(long)quantity*recipe.output.quantity),missingKnown?missingCost:null,members);
    }
    static long hourly(long gross,int minutes) {
        if(minutes<1 || minutes>1440) throw new IllegalArgumentException("Duration must be 1–1440 minutes");
        java.math.BigInteger rate=java.math.BigInteger.valueOf(gross).multiply(java.math.BigInteger.valueOf(60)).divide(java.math.BigInteger.valueOf(minutes));
        return rate.max(java.math.BigInteger.valueOf(Long.MIN_VALUE)).min(java.math.BigInteger.valueOf(Long.MAX_VALUE)).longValueExact();
    }
    static Set<Integer> priceIds() {
        Set<Integer> ids=new TreeSet<>();
        for(EquipmentAdvisor.Option option:EquipmentAdvisor.OPTIONS) ids.add(option.id);
        for(Recipe recipe:RECIPES) { ids.add(recipe.output.id); for(Material m:recipe.inputs) ids.add(m.id); }
        return Collections.unmodifiableSet(ids);
    }
}
