package de.gioh.client;

import de.gioh.client.module.Category;
import de.gioh.client.module.Module;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Util;
import java.util.ArrayList;
import java.util.List;
import java.util.ArrayList;
import java.util.Locale;

/** Main GIOH Click GUI. */
public final class GiohScreen extends Screen {
    private enum Page { COMBAT, MOVEMENT, RENDER, PLAYER, WORLD, HUD, MISC, SETTINGS, MODS }
    private Page page = lastPage;
    private EditBox search;
    private final List<Button> moduleButtons = new ArrayList<>();
    private int scroll;
    private final List<String> categories = List.of("Combat", "Movement", "Render", "Player", "World", "HUD", "Misc", "Settings", "Mods");
    private static Page lastPage = Page.COMBAT;
    private Category cat() { return page.ordinal() < Category.values().length ? Category.values()[page.ordinal()] : null; }
    private List<Module> matches() {
        Category c = cat();
        List<Module> out = new ArrayList<>();
        if (c == null) return out;
        String q = search == null ? "" : search.getValue().toLowerCase(Locale.ROOT);
        for (Module m : GiohModules.in(c))
            if (m.name.toLowerCase(Locale.ROOT).contains(q) || m.description.toLowerCase(Locale.ROOT).contains(q)) out.add(m);
        return out;
    }
    public GiohScreen() { super(Component.literal("GIOH CLIENT")); }

    @Override protected void init() { rebuild(); }
    private int left() { return Math.max(8, (width - 660) / 2); }
    private int top() { return Math.max(8, (height - 390) / 2); }
    private void rebuild() {
        lastPage = page;
        String previousQuery = cat() != null && search != null ? search.getValue() : "";
        clearWidgets();
        moduleButtons.clear();
        int l=left(), t=top();
        for (int i=0;i<categories.size();i++) {
            final Page target=Page.values()[i]; if (target != page) previousQuery = "";
            addRenderableWidget(Button.builder(Component.literal(categories.get(i)), b->{page=target;scroll=0;rebuild();})
                    .bounds(l+14,t+68+i*32,132,27).build());
        }
        int cx=l+166, cy=t+100;
        if (cat()!=null) {
            search=new EditBox(font,cx, t+65, 280, 22, Component.literal("Search modules"));
            search.setHint(Component.literal("Search modules..."));
            search.setValue(previousQuery);
            search.setResponder(value->{scroll=0;rebuildModuleButtons();});
            addRenderableWidget(search);
            rebuildModuleButtons();
            if (page==Page.HUD) {
            addRenderableWidget(Button.builder(Component.literal("HUD position  ◀"),b->{GiohClient.SETTINGS.hudX=Math.max(0,GiohClient.SETTINGS.hudX-5);save();})
                    .bounds(cx+300,cy+4,112,23).build());
            addRenderableWidget(Button.builder(Component.literal("▶"),b->{GiohClient.SETTINGS.hudX+=5;save();})
                    .bounds(cx+418,cy+4,38,23).build());
            addRenderableWidget(Button.builder(Component.literal("HUD scale  −"),b->{GiohClient.SETTINGS.hudScale=Math.max(.6f,GiohClient.SETTINGS.hudScale-.1f);save();})
                    .bounds(cx+300,cy+35,112,23).build());
            addRenderableWidget(Button.builder(Component.literal("+"),b->{GiohClient.SETTINGS.hudScale=Math.min(2f,GiohClient.SETTINGS.hudScale+.1f);save();})
                    .bounds(cx+418,cy+35,38,23).build());
            addRenderableWidget(Button.builder(Component.literal("Move HUD up"),b->{GiohClient.SETTINGS.hudY=Math.max(0,GiohClient.SETTINGS.hudY-5);save();})
                    .bounds(cx+300,cy+66,156,23).build());
            addRenderableWidget(Button.builder(Component.literal("Move HUD down"),b->{GiohClient.SETTINGS.hudY+=5;save();})
                    .bounds(cx+300,cy+97,156,23).build());
            }
        } else if (page==Page.SETTINGS) {
            addToggle("Interface animations",GiohClient.SETTINGS.animations,()->GiohClient.SETTINGS.animations=!GiohClient.SETTINGS.animations,cx,cy);
            addToggle("Language: Deutsch / English",GiohClient.SETTINGS.german,()->GiohClient.SETTINGS.german=!GiohClient.SETTINGS.german,cx,cy+36);
            addToggle("Compact HUD",GiohClient.SETTINGS.compactHud,()->GiohClient.SETTINGS.compactHud=!GiohClient.SETTINGS.compactHud,cx,cy+72);
            addRenderableWidget(Button.builder(Component.literal("Accent color: Violet / Cyan"),b->{GiohClient.SETTINGS.accentColor=GiohClient.SETTINGS.accentColor==0xFF9B72F2?0xFF55C8E8:0xFF9B72F2;save();})
                    .bounds(cx,cy+112,220,25).build());
            addRenderableWidget(Button.builder(Component.literal("Reset all settings"),b->{GiohClient.SETTINGS.reset();rebuild();})
                    .bounds(cx,cy+150,180,25).build());
        } else if (page==Page.MODS) {
            // Installed Fabric mods are rendered from Fabric Loader metadata below.
        }
        addRenderableWidget(Button.builder(Component.literal("CLOSE"),b->onClose()).bounds(l+570,t+350,74,25).build());
    }

    private void rebuildModuleButtons() {
        if (cat()==null || search==null) return;
        for (Button old : moduleButtons) removeWidget(old);
        moduleButtons.clear();
        int x=left()+166, y=top()+100;
        List<Module> matches=matches();
        scroll=Math.min(scroll,Math.max(0,matches.size()-4));
        int start=scroll;
        for(int i=start;i<Math.min(matches.size(),start+4);i++) {
            Module module=matches.get(i); int yy=y+(i-start)*59;
            Button toggle=Button.builder(Component.literal(module.action?"RUN":(module.enabled?"ON":"OFF")),b->{module.setEnabled(!module.enabled);GiohModules.markDirty();rebuild();})
                    .bounds(x+205,yy+4,55,22).build();
            moduleButtons.add(toggle); addRenderableWidget(toggle);
            Button cfg=Button.builder(Component.literal("Settings"),b->minecraft.setScreen(new ModuleSettingsScreen(module,this)))
                    .bounds(x+205,yy+28,55,17).build();
            moduleButtons.add(cfg); addRenderableWidget(cfg);
        }
        if(matches.size()>4) {
            Button up=Button.builder(Component.literal("▲"),b->{scroll=Math.max(0,scroll-1);rebuild();}).bounds(x+268,y+5,28,22).build();
            Button down=Button.builder(Component.literal("▼"),b->{scroll=Math.min(matches.size()-4,scroll+1);rebuild();}).bounds(x+268,y+34,28,22).build();
            moduleButtons.add(up); moduleButtons.add(down); addRenderableWidget(up); addRenderableWidget(down);
        }
    }

    @Override public boolean mouseScrolled(double mx,double my,double sx,double sy) {
        if (cat()!=null) {
            int n=matches().size();
            if (n>4) { scroll=Math.max(0,Math.min(n-4,scroll-(int)Math.signum(sy))); rebuild(); return true; }
        }
        return super.mouseScrolled(mx,my,sx,sy);
    }

    private void addToggle(String label,boolean enabled,Runnable action,int x,int y) {
        addRenderableWidget(Button.builder(Component.literal(label+"   ["+(enabled?"ON":"OFF")+"]"),b->{action.run();save();rebuild();})
                .bounds(x,y,250,27).build());
    }
    private static void save(){GiohClient.SETTINGS.save();}

    @Override public void render(GuiGraphics g,int mouseX,int mouseY,float delta) {
        renderBackground(g,mouseX,mouseY,delta);
        int l=left(),t=top(),accent=GiohClient.SETTINGS.accentColor;
        long now=Util.getMillis();
        int glow=GiohClient.SETTINGS.animations?(int)(Math.sin(now/550.0)*5):0;
        g.fill(l-3,t-3,l+663,t+393,0x99000000);
        g.fill(l,t,l+660,t+390,0xF20C0B12);
        g.fill(l,t,l+660,t+3,accent);
        g.fill(l,t+3,l+150,t+390,0xF211101A);
        g.fill(l+150,t+3,l+151,t+390,0xFF30283A);
        g.fill(l+166,t+45,l+646,t+46,0xFF30283A);
        g.drawString(font,"GIOH",l+16,t+15,accent,false);
        g.drawString(font,"CLIENT",l+53,t+15,0xFFF4F0FA,false);
        g.drawString(font,"1.21.11  /  FABRIC",l+16,t+37,0xFF8F899D,false);
        g.drawString(font,"GIOH CLIENT  •  " + page.name(),l+166,t+17,0xFFF4F0FA,false);
        g.drawString(font,"MODULAR CLIENT INTERFACE",l+465,t+19,0xFF827B91,false);
        for(int i=0;i<categories.size();i++) {
            int yy=t+68+i*32;
            if(Page.values()[i]==page) {g.fill(l+9,yy-2,l+145,yy+26,0xFF292035);g.fill(l+9,yy-2,l+12,yy+26,accent);}
            g.drawString(font,categories.get(i),l+23,yy+7,Page.values()[i]==page?0xFFFFFFFF:0xFFAAA4B6,false);
        }
        if(cat()!=null) {
            g.drawString(font,page.name()+" MODULES",l+166,t+53,accent,false);
            int x=l+166,y=t+100;
            List<Module> matches=matches();
            int start=Math.min(scroll,Math.max(0,matches.size()-4));
            if (matches.isEmpty()) g.drawString(font,"No modules found.",x,y,0xFFBDB6C9,false);
            for(int i=start;i<Math.min(matches.size(),start+4);i++) {
                Module m=matches.get(i); int yy=y+(i-start)*59;
                g.fill(x,yy,x+294,yy+49,0xFF17151F);g.fill(x,yy,x+2,yy+49,m.enabled?accent:0xFF494451);
                String nm=m.name+(m.key>0?"  ["+de.gioh.client.gui.KeyNames.of(m.key)+"]":"");
                g.drawString(font,nm,x+12,yy+9,0xFFF1EDF8,false);
                String d=m.description;
                while (font.width(d)>185 && d.length()>4) d=d.substring(0,d.length()-4)+"...";
                g.drawString(font,d,x+12,yy+26,0xFF918A9E,false);
                g.fill(x+205,yy+4,x+260,yy+26,m.enabled?0xFF332548:0xFF25232B);
            }
            if (page==Page.HUD) {
            g.drawString(font,"HUD POSITION",x+300,y+4,accent,false);
            g.drawString(font,"X: "+GiohClient.SETTINGS.hudX+"   Y: "+GiohClient.SETTINGS.hudY,x+300,y+25,0xFFBDB6C9,false);
            g.drawString(font,"Scale: "+String.format(Locale.ROOT,"%.1fx",GiohClient.SETTINGS.hudScale),x+300,y+58,0xFFBDB6C9,false);
            g.drawString(font,"Changes save automatically",x+300,y+144,0xFF777184,false);
            }
        } else if(page==Page.MODS) {
            g.drawString(font,"INSTALLED FABRIC MODS",l+166,t+57,accent,false);
            int y=t+83; int shown=0;
            for(ModContainer mod:FabricLoader.getInstance().getAllMods()) {
                if(shown++>=13) break;
                String name=mod.getMetadata().getName(); String version=mod.getMetadata().getVersion().getFriendlyString();
                g.fill(l+166,y-3,l+644,y+19,0xFF17151F);
                g.drawString(font,name,l+176,y+3,0xFFEDE9F5,false);
                g.drawString(font,version,l+560,y+3,0xFFAAA2B8,false);
                y+=23;
            }
            g.drawString(font,"Fabric loads mods at startup; runtime enable/disable is not supported.",l+166,t+340,0xFF8D879A,false);
        } else if(page==Page.SETTINGS) {
            g.drawString(font,"CLIENT PREFERENCES",l+166,t+57,accent,false);
            g.drawString(font,"Keybind: Ü (changeable in Minecraft Controls)",l+166,t+260,0xFFAAA3B8,false);
            g.drawString(font,"Settings are stored in config/gioh-client.json",l+166,t+280,0xFFAAA3B8,false);
        }
        g.drawString(font,"GIOH CLIENT  /  BUILT FOR FABRIC",l+16,t+367,0xFF625C6F,false);
        super.render(g,mouseX,mouseY,delta);
    }
    @Override public boolean isPauseScreen(){return false;}
}
