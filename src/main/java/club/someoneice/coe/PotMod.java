package club.someoneice.coe;

import club.someoneice.cookie.util.ObjectUtil;
import club.someoneice.pineapplepsychic.util.Util;
import com.google.common.collect.ImmutableList;
import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.Mod;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;
import net.minecraft.block.Block;
import net.minecraft.block.BlockFire;
import net.minecraft.block.BlockTrapDoor;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemFood;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.potion.PotionEffect;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.ChunkPosition;
import net.minecraft.world.World;
import net.minecraftforge.common.MinecraftForge;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import rc55.mc.cauldronpp.block.CppCauldronBlock;
import rc55.mc.cauldronpp.tileEntity.CppCauldronTileEntity;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

@Mod(modid = PotMod.ID)
public final class PotMod {
    public static final String ID = "the_cauldron_of_excellence";
    public static final Logger LOGGER = LogManager.getLogger(ID);

    public static final Item CUSTOM_STEW = new ItemFoodStew();

    public PotMod() {}

    @Mod.EventHandler
    public void preInit(final FMLPreInitializationEvent event) {
        PotMod.LOGGER.info("Write to the nbt!");

        MinecraftForge.EVENT_BUS.register(ModPlayerEvents.INSTANCE);
        FMLCommonHandler.instance().bus().register(ModPlayerEvents.INSTANCE);

        recipesInit();
    }

    static boolean canBePotMode(final World world, final ChunkPosition pos) {
        final Block block = world.getBlock(pos.chunkPosX, pos.chunkPosY, pos.chunkPosZ);
        if (!(block instanceof CppCauldronBlock)) {
            return false;
        }

        final TileEntity tile = world.getTileEntity(pos.chunkPosX, pos.chunkPosY, pos.chunkPosZ);
        if (!(tile instanceof CppCauldronTileEntity)) {
            return false;
        }

        final Block up = world.getBlock(pos.chunkPosX, pos.chunkPosY + 1, pos.chunkPosZ);
        final Block down = world.getBlock(pos.chunkPosX, pos.chunkPosY - 1, pos.chunkPosZ);

        return up instanceof BlockTrapDoor && down instanceof BlockFire;
    }

    static boolean canPutIntoPot(final CppCauldronTileEntity tile, final ItemStack pStack) {
        final boolean flagPotIsReady = !tile.isEmpty() && tile.isWater();
        final boolean flagIsFood = pStack.getItem() instanceof ItemFood;
        final boolean flagCanPut = CookingRecipes.SET_ITEM_CAN_PUT.stream().anyMatch(it -> Util.itemStackEquals(it, pStack));
        return flagPotIsReady && (flagIsFood || flagCanPut);
    }

    @Nullable
    static ItemStack findRecipeWithOther(final CppCauldronTileEntity tile, final ItemStack pStack) {
        final List<ItemStack> items = getItemFromPot(tile);
        final RecipeCook recipeCook = CookingRecipes.getRecipes().stream()
                .filter(it -> it.match(items, pStack))
                .findFirst()
                .orElse(null);
        return Objects.isNull(recipeCook) ? null : recipeCook.getOutput();
    }

    @Nullable
    static ItemStack findRecipeWithBowl(final CppCauldronTileEntity tile) {
        ItemStack output;
        output = findRecipeWithOther(tile, new  ItemStack(Items.bowl));
        if (Objects.nonNull(output)) {
            return output;
        }

        final List<ItemStack> items = getItemFromPot(tile);
        if (items.isEmpty()) {
            return null;
        }

        int hunger = 0;
        float saturation = 0;

        for (ItemStack item : items) {
            if (!(item.getItem() instanceof ItemFood)) {
                hunger += 1;
            }

            ItemFood food = (ItemFood) item.getItem();
            hunger += food.func_150905_g(item) / 3;
            saturation += food.func_150906_h(item);
        }

        saturation *= 0.5f;

        final CookingRecipes.CustomStewBuilder builder = new CookingRecipes.CustomStewBuilder()
                .isDrink()
                .setHunger(hunger)
                .setSaturation(saturation)
                .setIcon(new ItemStack(Items.mushroom_stew))
                .setCraftingItem(new ItemStack(Items.bowl))
                .setMaxStack(1)
                .setMaxUsage(items.size() / 2);

        for (Map.Entry<ItemStack, Set<PotionEffect>> entry : CookingRecipes.SET_POTION_EFFECTS.entrySet()) {
            items.stream()
                    .filter(it -> Util.itemStackEquals(it, entry.getKey()))
                    .findFirst()
                    .ifPresent(stack -> entry.getValue().forEach(builder::addEffect));
        }

        return builder.build();
    }

    static List<ItemStack> getItemFromPot(final CppCauldronTileEntity tile) {
        final NBTTagCompound tag = ObjectUtil.objectDo(new NBTTagCompound(), it -> {
            tile.writeToNBT(it);
            return it.getCompoundTag("potModNBTTagCompound");
        });
        final NBTTagList potList = tag.hasKey("potList")
                ? (NBTTagList) tag.getTag("potList")
                : null;
        if (Objects.isNull(potList) || potList.tagCount() == 0) {
            return ImmutableList.of();
        }

        final ImmutableList.Builder<ItemStack> builder = ImmutableList.builder();
        for (int i = 0; i < potList.tagCount(); i++) {
            final NBTTagCompound tagCompound = potList.getCompoundTagAt(i);
            final ItemStack item = ItemStack.loadItemStackFromNBT(tagCompound);
            if (Objects.isNull(item)) {
                continue;
            }
            builder.add(item);
        }
        return builder.build();
    }

    static void addItemToPot(final CppCauldronTileEntity tile, final ItemStack pStack, final EntityPlayer player) {
        final NBTTagCompound tagCompound = new NBTTagCompound();
        tile.writeToNBT(tagCompound);

        final NBTTagCompound tag = tagCompound.getCompoundTag("potModNBTTagCompound");
        final NBTTagList potList = tag.hasKey("potList")
                ? (NBTTagList) tag.getTag("potList")
                : new NBTTagList();
        if (potList.tagCount() >= 6) {
            return;
        }
        final ItemStack stack = new ItemStack(pStack.getItem());
        potList.appendTag(stack.writeToNBT(new NBTTagCompound()));
        tag.setTag("potList", potList);

        if (pStack.getItem().hasContainerItem(pStack)) {
            PotMod.givePlayerItemStack(pStack.getItem().getContainerItem(pStack), player);
        }

        if (!player.capabilities.isCreativeMode) {
            pStack.stackSize--;
            player.inventoryContainer.detectAndSendChanges();
        }

        tile.getWorldObj().playSoundEffect(tile.xCoord, tile.yCoord, tile.zCoord,
                "random.splash", 0.7F, 0.8F);

        tagCompound.setTag("potModNBTTagCompound", tag);
        tile.readFromNBT(tagCompound);
        syncTile(tile);
    }

    static void cleanFoods(final CppCauldronTileEntity tile) {
        final NBTTagCompound tagCompound = new NBTTagCompound();
        tile.writeToNBT(tagCompound);

        final NBTTagCompound tag = tagCompound.getCompoundTag("potModNBTTagCompound");
        if (tag.hasKey("potList")) {
            tag.removeTag("potList");
            tile.readFromNBT(tagCompound);
        }
    }

    static void givePlayerItemStack(final ItemStack pStack, final EntityPlayer pPlayer) {
        if (Objects.isNull(pStack)) {
            return;
        }
        if (!pPlayer.inventory.addItemStackToInventory(pStack)) {
            pPlayer.dropPlayerItemWithRandomChoice(pStack, false);
        }
    }

    static void syncTile(final CppCauldronTileEntity tile) {
        if (tile.getWorldObj().isRemote) {
            return;
        }

        ((List<EntityPlayerMP>) tile.getWorldObj().playerEntities).forEach(it ->
                    it.playerNetServerHandler.sendPacket(tile.getDescriptionPacket()));
    }

    public static void recipesInit() {
        CookingRecipes.addRecipe(Items.mushroom_stew, Items.bowl, Items.mushroom_stew);
        CookingRecipes.addRecipe(Items.mushroom_stew, Items.bowl, new ItemStack(Blocks.brown_mushroom), new ItemStack(Blocks.red_mushroom));
    }
}
