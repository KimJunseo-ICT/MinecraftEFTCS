package com.minecrafteft.client;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.text.Normalizer;
import java.util.regex.Pattern;

enum SurvivalNote {
    SE_01("light_bleeding", "가벼운 출혈", "Light Bleeding", Risk.MEDIUM, "injury"),
    SE_02("heavy_bleeding", "과다 출혈", "Heavy Bleeding", Risk.HIGH, "injury"),
    SE_03("fresh_wound", "급성 상처", "Fresh Wound", Risk.LOW, "injury"),
    SE_04("fracture", "골절 - 팔", "Fracture - Arm", Risk.LOW, "injury"),
    SE_05("fracture", "골절 - 다리", "Fracture - Leg", Risk.HIGH, "injury"),
    SE_06("dehydration", "탈수증", "Dehydration", Risk.MEDIUM, "injury"),
    SE_07("malnutrition", "영양실조", "Malnutrition", Risk.MEDIUM, "injury"),
    SE_08("fatigue", "탈진", "Fatigue", Risk.LOW, "debuff"),
    SE_09("on_painkillers", "진통제 복용", "On_Painkillers", Risk.NONE, "buff");

    enum Risk {
        HIGH("High",0xFF7878), MEDIUM("Medium",0xFFAD65), LOW("Low",0x8FD8F7), NONE("",0);
        final String label;
        final int color;
        Risk(String label,int color) { this.label=label;this.color=color; }
    }
    private static final List<SurvivalNote> ORDER=Arrays.stream(values())
            .sorted(Comparator.comparing(SurvivalNote::name).reversed()).toList();
    private static final Pattern LINK=Pattern.compile("\\{(SE_\\d{2})}");
    final String icon,korean,english,group;
    final Risk risk;
    SurvivalNote(String icon,String korean,String english,Risk risk,String group) {
        this.icon=icon;this.korean=korean;this.english=english;this.risk=risk;this.group=group;
    }
    private static String normalize(String value) {
        return Normalizer.normalize(value,Normalizer.Form.NFKC).toLowerCase(Locale.ROOT)
                .replace("_","").replace("-","").replaceAll("\\s+","");
    }
    static List<SurvivalNote> find(String text) {
        String needle=normalize(text);
        return ORDER.stream().filter(n->normalize(n.korean).contains(needle) || normalize(n.english).contains(needle)).toList();
    }
    String label() {
        String key=switch(this) {
            case SE_04 -> "fracture_arm";
            case SE_05 -> "fracture_leg";
            default -> icon;
        };
        return Component.translatable("status.minecrafteft."+key).getString();
    }
    String title() {
        return normalize(label()).equals(normalize(english))?label():label()+" ("+english+")";
    }
    static MutableComponent text(String key) { return Component.translatable("note.minecrafteft."+key); }
    MutableComponent field(String key) { return text(name()+"."+key); }
    static Component linkedText(String source) {
        var result=Component.empty();
        var matcher=LINK.matcher(source);
        int from=0;
        while(matcher.find()) {
            var target=valueOf(matcher.group(1));
            result.append(source.substring(from,matcher.start()));
            result.append(Component.literal(target.label()).withStyle(style->style.withColor(0x82D9FF)
                    .withUnderlined(true).withInsertion(target.name())));
            from=matcher.end();
        }
        return result.append(source.substring(from));
    }
}
