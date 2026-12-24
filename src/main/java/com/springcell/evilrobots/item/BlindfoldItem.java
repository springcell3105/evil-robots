package com.springcell.evilrobots.item;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterials;
import net.minecraft.world.item.ItemStack;

/** A craftable, wearable blindfold with a dedicated eye-band armor texture. */
public class BlindfoldItem extends ArmorItem {
    public BlindfoldItem(Properties properties) {
        super(ArmorMaterials.LEATHER, ArmorItem.Type.HELMET, properties.stacksTo(1));
    }

    @Override
    public String getArmorTexture(ItemStack stack, Entity entity, EquipmentSlot slot, String type) {
        return "evilrobots:textures/models/armor/blindfold_layer_1.png";
    }
}
