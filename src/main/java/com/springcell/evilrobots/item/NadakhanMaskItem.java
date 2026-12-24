package com.springcell.evilrobots.item;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterials;
import net.minecraft.world.item.ItemStack;

/** A wearable orange mask that triggers Springcell4216's fear weakness. */
public class NadakhanMaskItem extends ArmorItem {
    public NadakhanMaskItem(Properties properties) {
        super(ArmorMaterials.LEATHER, ArmorItem.Type.HELMET, properties.stacksTo(1));
    }

    @Override
    public String getArmorTexture(ItemStack stack, Entity entity, EquipmentSlot slot, String type) {
        return "evilrobots:textures/models/armor/nadakhan_mask_layer_1.png";
    }
}
