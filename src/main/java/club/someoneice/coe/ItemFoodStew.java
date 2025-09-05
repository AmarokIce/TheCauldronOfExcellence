package club.someoneice.coe;

import cpw.mods.fml.common.registry.GameRegistry;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.resources.I18n;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.EnumAction;
import net.minecraft.item.ItemFood;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.IIcon;
import net.minecraft.world.World;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.List;
import java.util.Objects;

public final class ItemFoodStew extends ItemFood {
    public static final String MAX_STACK_LIMIT_KEY = "stewMaxStackLimit";
    public static final String USAGE_COUNT_LIMIT_KEY = "stewUsageCount";
    public static final String MAX_USAGE_COUNT_LIMIT_KEY = "stewMaxUsageCount";
    public static final String CRAFTING_ITEM_KEY = "stewCraftingItem";
    public static final String ICON_KEY = "stewIcon";
    public static final String UNLOCALIZED_NAME_KEY = "stewUnlocalizedName";
    public static final String STEW_DRINK_FLAG = "stewDrinkFlag";

    public static final String HUNGER_VALUE_KEY = "stewHungerValue";
    public static final String SATURATION_KEY = "stewSaturation";
    public static final String EFFECTS_KEY = "stewEffects";

    ItemFoodStew() {
        super(0, 0.0f, false);

        this.setAlwaysEdible();

        final String name = "custon_stew";
        this.setUnlocalizedName(name);

        GameRegistry.registerItem(this, name);
    }

    public static ItemStack createCustomFoodStack(final int hunger, final float saturation,
                                                  final int maxStack, final int maxUsage,
                                                  final boolean isDrink,
                                                  @Nullable final PotionEffect[] effects,
                                                  @Nullable final ItemStack craftingItem,
                                                  @Nullable final ItemStack itemIcon,
                                                  @Nullable final String name) {
        final ItemStack stewBasic = new ItemStack(PotMod.CUSTOM_STEW);
        final NBTTagCompound tag = stewBasic.hasTagCompound() ? stewBasic.getTagCompound() : new NBTTagCompound();
        tag.setInteger(HUNGER_VALUE_KEY, hunger);
        tag.setFloat(SATURATION_KEY, saturation);
        tag.setInteger(MAX_STACK_LIMIT_KEY, maxStack);
        tag.setInteger(MAX_USAGE_COUNT_LIMIT_KEY, maxUsage);
        tag.setBoolean(STEW_DRINK_FLAG, isDrink);

        if (Objects.nonNull(effects)) {
            final NBTTagList tagList = new NBTTagList();
            for (PotionEffect effect : effects) {
                tagList.appendTag(effect.writeCustomPotionEffectToNBT(new NBTTagCompound()));
            }
            tag.setTag(EFFECTS_KEY, tagList);
        }

        if (Objects.nonNull(craftingItem)) {
            tag.setTag(CRAFTING_ITEM_KEY, craftingItem.writeToNBT(new NBTTagCompound()));
        }

        if (Objects.nonNull(itemIcon)) {
            tag.setTag(ICON_KEY, itemIcon.writeToNBT(new NBTTagCompound()));
        }

        if (Objects.nonNull(name)) {
            tag.setString(UNLOCALIZED_NAME_KEY, name);
        }

        stewBasic.setTagCompound(tag);
        return stewBasic;
    }

    @Override
    public ItemStack onEaten(final ItemStack pStack, final World pWorld, final EntityPlayer pUser) {
        if (pUser.worldObj.isRemote) {
            return pStack;
        }

        final NBTTagCompound tag = pStack.getTagCompound();
        if (Objects.isNull(tag) || tag.hasNoTags()) {
            pStack.stackSize -= 1;
            return pStack;
        }

        handleFoodAndEffect(tag, pUser, pWorld);

        if (pUser.capabilities.isCreativeMode) {
            @Nullable final ItemStack craftingItem = this.hasContainerItem(pStack) ? this.getContainerItem(pStack) : null;
            if (Objects.nonNull(craftingItem)) {
                PotMod.givePlayerItemStack(craftingItem, pUser);
            }
            return pStack;
        }

        if (handleUsageCount(tag)) {
            pStack.stackSize -= 1;
            @Nullable final ItemStack craftingItem = this.hasContainerItem(pStack) ? this.getContainerItem(pStack) : null;
            if (Objects.nonNull(craftingItem)) {
                PotMod.givePlayerItemStack(craftingItem, pUser);
            }
        }

        return pStack;
    }

    private void handleFoodAndEffect(@Nonnull NBTTagCompound pTag, @Nonnull EntityPlayer pUser, @Nonnull World pWorld) {
        final int hunger = pTag.hasKey(HUNGER_VALUE_KEY) ? pTag.getInteger(HUNGER_VALUE_KEY) : 0;
        final float saturation = pTag.hasKey(SATURATION_KEY) ? pTag.getFloat(SATURATION_KEY) : 0.0f;

        pUser.getFoodStats().addStats(hunger, saturation);
        pWorld.playSoundAtEntity(pUser, "random.burp", 0.7F,
                pWorld.rand.nextFloat() * 0.1F + 0.9F);

        if (!pTag.hasKey(EFFECTS_KEY)) {
            return;
        }

        final NBTTagList effectList = ((NBTTagList) pTag.getTag(EFFECTS_KEY));
        for (int i = 0; i < effectList.tagCount(); i++) {
            final NBTTagCompound tag = effectList.getCompoundTagAt(i);
            final PotionEffect effect = PotionEffect.readCustomPotionEffectFromNBT(tag);
            if (Objects.isNull(effect)) {
                continue;
            }
            pUser.addPotionEffect(effect);
        }
    }

    private boolean handleUsageCount(@Nonnull final NBTTagCompound pTag) {
        int usageCount;
        if (!pTag.hasKey(MAX_USAGE_COUNT_LIMIT_KEY)) {
            return true;
        }

        if (!pTag.hasKey(USAGE_COUNT_LIMIT_KEY)) {
            pTag.setInteger(USAGE_COUNT_LIMIT_KEY, (usageCount = pTag.getInteger(MAX_USAGE_COUNT_LIMIT_KEY)));
        } else {
            usageCount =  pTag.getInteger(USAGE_COUNT_LIMIT_KEY);
        }

        usageCount -= 1;
        if (usageCount > 0) {
            pTag.setInteger(USAGE_COUNT_LIMIT_KEY, usageCount);
            return false;
        }

        usageCount = pTag.getInteger(MAX_USAGE_COUNT_LIMIT_KEY);
        pTag.setInteger(USAGE_COUNT_LIMIT_KEY, usageCount);
        return true;
    }

    @Override
    public void addInformation(@Nullable final ItemStack pStack, @Nullable final EntityPlayer pPlayer,
                               @Nonnull final List pList, final boolean pFlag) {
        super.addInformation(pStack, pPlayer, pList, pFlag);

        if (Objects.isNull(pStack)) {
            return;
        }

        final NBTTagCompound tag = pStack.getTagCompound();
        if (Objects.isNull(tag) || tag.hasNoTags()) {
            return;
        }

        final int hunger = tag.hasKey(HUNGER_VALUE_KEY) ? tag.getInteger(HUNGER_VALUE_KEY) : 0;
        final float saturation = tag.hasKey(SATURATION_KEY) ? tag.getFloat(SATURATION_KEY) : 0.0f;
        final int usageCount = tag.hasKey(USAGE_COUNT_LIMIT_KEY)
                ? tag.getInteger(USAGE_COUNT_LIMIT_KEY)
                : tag.hasKey(MAX_USAGE_COUNT_LIMIT_KEY)
                    ? tag.getInteger(MAX_USAGE_COUNT_LIMIT_KEY)
                    : 1;
        final StringBuilder builder = new StringBuilder();
        builder.append("Hunger: ").append(hunger).append("\n")
                .append("Saturation: ").append(saturation).append("\n")
                .append("Usage Count: ").append(usageCount);
        builder.trimToSize();
        for (String s : builder.toString().split("\n")) {
            pList.add(s);
        }

        if (!tag.hasKey(EFFECTS_KEY)) {
            return;
        }

        final NBTTagList effectList = ((NBTTagList) tag.getTag(EFFECTS_KEY));
        if (effectList.tagCount() <= 0) {
            return;
        }

        final StringBuilder effectBuilder = new StringBuilder().append("Effects: [\n");
        for (int i = 0; i < effectList.tagCount(); i++) {
            final NBTTagCompound tagCompound = effectList.getCompoundTagAt(i);
            final PotionEffect effect = PotionEffect.readCustomPotionEffectFromNBT(tagCompound);
            effectBuilder.append(effect.getEffectName()).append("\n");
        }
        effectBuilder.append("]");
        effectBuilder.trimToSize();
        for (String s : effectBuilder.toString().split("\n")) {
            pList.add(s);
        }
    }

    @Override
    public EnumAction getItemUseAction(final ItemStack pStack) {
        final NBTTagCompound tag = pStack.getTagCompound();
        if (Objects.isNull(tag) || tag.hasNoTags() || !tag.hasKey(STEW_DRINK_FLAG)) {
            return EnumAction.eat;
        }

        return tag.getBoolean(STEW_DRINK_FLAG) ? EnumAction.drink : EnumAction.eat;
    }

    @Override
    public String getUnlocalizedName(final ItemStack pStack) {
        final NBTTagCompound tag = pStack.getTagCompound();
        if (Objects.isNull(tag) || tag.hasNoTags() || !tag.hasKey(UNLOCALIZED_NAME_KEY)) {
            return super.getUnlocalizedName();
        }

        return tag.getString(UNLOCALIZED_NAME_KEY);
    }

    @Override
    public String getItemStackDisplayName(final ItemStack pStack) {
        final NBTTagCompound tag = pStack.getTagCompound();
        if (Objects.isNull(tag) || tag.hasNoTags() || !tag.hasKey(UNLOCALIZED_NAME_KEY)) {
            return super.getUnlocalizedName();
        }

        return I18n.format(tag.getString(UNLOCALIZED_NAME_KEY));
    }

    @Override
    public int getItemStackLimit(final ItemStack stack) {
        final NBTTagCompound tag = stack.getTagCompound();
        if (Objects.isNull(tag) || tag.hasNoTags() || !tag.hasKey(MAX_STACK_LIMIT_KEY)) {
            return 1;
        }

        return tag.getInteger(MAX_STACK_LIMIT_KEY);
    }

    @Override
    public boolean hasContainerItem(final ItemStack stack) {
        final NBTTagCompound tag = stack.getTagCompound();
        if (Objects.isNull(tag) || tag.hasNoTags()) {
            return false;
        }

        return tag.hasKey(CRAFTING_ITEM_KEY);
    }

    @Override
    public ItemStack getContainerItem(final ItemStack itemStack) {
        final NBTTagCompound tag = itemStack.getTagCompound();
        if (Objects.isNull(tag) || tag.hasNoTags()) {
            return null;
        }

        return ItemStack.loadItemStackFromNBT(tag.getCompoundTag(CRAFTING_ITEM_KEY));
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(final ItemStack stack, final int renderPass, final EntityPlayer player,
                         final ItemStack usingItem, final int useRemaining) {
        final ItemStack iconItem = getIconByStack(stack);
        return iconItem.getItem().getIcon(iconItem, renderPass, player, usingItem, useRemaining);
    }

    @Override
    public IIcon getIconIndex(final ItemStack stack) {
        final ItemStack iconItem = getIconByStack(stack);
        return iconItem.getItem().getIconIndex(iconItem);
    }

    private static ItemStack getIconByStack(final ItemStack stack) {
        final NBTTagCompound tag = stack.getTagCompound();
        if (Objects.isNull(tag) || tag.hasNoTags() || !tag.hasKey(ICON_KEY)) {
            return new ItemStack(Items.mushroom_stew);
        }

        final ItemStack itemIcon = ItemStack.loadItemStackFromNBT(tag.getCompoundTag(ICON_KEY));
        if (Objects.isNull(itemIcon)) {
            return new ItemStack(Items.mushroom_stew);
        }

        return itemIcon;
    }

    @Override
    public ItemStack onItemRightClick(final ItemStack pStack, final World pWorld, final EntityPlayer pEntity) {
        pEntity.setItemInUse(pStack, this.getMaxItemUseDuration(pStack));
        return pStack;
    }
}
