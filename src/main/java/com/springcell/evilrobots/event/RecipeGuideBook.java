package com.springcell.evilrobots.event;

import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import com.springcell.evilrobots.EvilRobots;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.WrittenBookItem;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.List;
import java.util.Objects;

@Mod.EventBusSubscriber(modid = EvilRobots.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class RecipeGuideBook {
    private static final String RECEIVED_TAG = "evilrobots_recipe_guide_received";

    private RecipeGuideBook() {}

    @SubscribeEvent
    public static void onPlayerJoin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        CompoundTag persistent = player.getPersistentData();
        if (persistent.getBoolean(RECEIVED_TAG)) return;

        var recipeManager = player.server.getRecipeManager();
        List<Recipe<?>> modRecipes = recipeManager.getRecipeIds().stream()
                .filter(id -> EvilRobots.MOD_ID.equals(id.getNamespace()))
                .map(id -> recipeManager.byKey(id).orElse(null))
                .filter(Objects::nonNull)
                .toList();
        player.awardRecipes(modRecipes);

        ItemStack book = createGuideBook();
        if (!player.getInventory().add(book)) {
            player.drop(book, false);
        }
        persistent.putBoolean(RECEIVED_TAG, true);
    }

    private static ItemStack createGuideBook() {
        ItemStack book = new ItemStack(Items.WRITTEN_BOOK);
        CompoundTag tag = book.getOrCreateTag();
        tag.putString("title", "Evil Robots Tarif Kitabı");
        tag.putString("author", "Furkan Prime");

        ListTag pages = new ListTag();
        addPage(pages, "EVIL ROBOTS\n\nTarif Rehberi\n\nBu kitap moddaki özel eşyaların yapım tariflerini içerir. Tarifler ayrıca oyun içi tarif kitabına da açılmıştır.");
        addPage(pages, "ROBOT MALZEMELERİ\n\nRobot Çekirdeği\n3x3: Kırmızı Taş Bloğu / Ender Gözü / Elmas Bloğu düzeninde; köşeler kırmızı taş bloğu, kenar ortaları Ender Gözü, merkez elmas bloğu.\n\nRobot Parçaları\nDemir külçesi ve kırmızı taş ile çevrili merkezde Robot Çekirdeği. 4 adet verir.");
        addPage(pages, "DURUM TABLETİ\n\n3x3 tarif: Demir külçeleri köşelerde ve yanlarda; kırmızı taş ortalarda; merkezde elmas.\n\nROBOT KAFALARI\nSpringcell: Demir külçeleri ve merkezde Robot Çekirdeği.\nFurkan2460: Altın külçeleri ve merkezde Robot Çekirdeği.");
        addPage(pages, "ROBOT KAFALARI\n\nitsselo2: Üst sırada 3 bakır külçesi; orta sırada demir, Robot Çekirdeği, demir; alt ortada demir.\nBüyükkfc: Tuğlalarla çevrili Robot Çekirdeği, alt ortada demir külçesi.");
        addPage(pages, "ROBOTLAR\n\nSpringcell, furkan2460, itsselo2 ve Büyükkfc robotlarının ortak gövde tarifi: Üst sırada demir blok - cam - demir blok; orta sırada kırmızı taş - gözlemci - kırmızı taş; alt sırada demir bloklar ve ilgili robot kafası.");
        addPage(pages, "SİLAHLAR\n\nEnerji Tüfeği: Demir külçeleri, kırmızı taş, elmas ve Blaze çubuğu.\nŞok Kılıcı: 2 yıldırım çubuğu ve elmas kılıç.\nAğır Çekiç: 2 demir bloğu, elmas ve 2 çubuk.");
        addPage(pages, "EKİPMAN\n\nEnerji Kalkanı: Demir külçeleri, kırmızı taş ve elmas.\nÇekim Kancası: Zincir, demir külçesi ve ip.\nGüç Eldiveni: 2 Netherite külçesi, elmas ve demir külçeleri.");
        addPage(pages, "TEKNOLOJİ\n\nSinyal Kesici: Demir külçeleri, kırmızı taş, saat ve pusula.\nEMP Bombası: Demir külçeleri, kırmızı taş ve barut; 2 adet verir.\nNano İyileştirici: Işıltı taşı tozu, şeker, kırmızı taş ve elmas; 2 adet verir.");
        addPage(pages, "PORTAL TEKNOLOJİSİ\n\nPortal Silahı: Üst ortada Ender Gözü; orta sırada demir - elmas - demir; alt ortada demir.\nPrime Portal Anahtarı: Ender incileri, Ender gözleri, obsidyen ve Robot Çekirdeği.");
        addPage(pages, "DİĞER EŞYALAR\n\nPrime Dönüş İşaretçisi: Işıltı taşı tozu, obsidyen ve Ender Gözü.\nKorsan Göz Bandı: 3 deri ve 1 ip.\nNadakhan Maskesi: 3 turuncu yün ve 1 ip.");
        addPage(pages, "ÇEREZ TEKNOLOJİSİ\n\nÇerez Patlatıcı: 2 TNT, 2 barut ve 1 çerez; 2 adet verir.\nÇerez Patlatan: 2 Robot Parçası, 2 Robot Çekirdeği ve 1 Çerez Patlatıcı.");
        addPage(pages, "İPUCU\n\nBu kitaptaki tarifler 3x3 çalışma masasında hazırlanır. Tarifler oyuncuya otomatik olarak açılır; çalışma masasındaki tarif kitabından da görüntülenebilir.");
        tag.put("pages", pages);
        WrittenBookItem.resolveBookComponents(book, null, null);
        return book;
    }

    private static void addPage(ListTag pages, String text) {
        JsonObject page = new JsonObject();
        page.add("text", new JsonPrimitive(text));
        pages.add(StringTag.valueOf(page.toString()));
    }
}
