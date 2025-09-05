package club.someoneice.coe;

import club.someoneice.pineapplepsychic.util.Util;
import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.world.ChunkPosition;
import net.minecraft.world.World;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import rc55.mc.cauldronpp.tileEntity.CppCauldronTileEntity;

import java.util.List;
import java.util.Objects;

public final class ModPlayerEvents {
    public static final ModPlayerEvents INSTANCE = new ModPlayerEvents();
    private ModPlayerEvents() {}

    @SubscribeEvent(priority = EventPriority.HIGH)
    public final void onPlayerUseCap(final PlayerInteractEvent event) {
        if (event.action != PlayerInteractEvent.Action.RIGHT_CLICK_BLOCK) {
            return;
        }

        final ChunkPosition pos = new ChunkPosition(event.x, event.y, event.z);
        final World world = event.world;

        if (world.isRemote || !PotMod.canBePotMode(world, pos)) {
            return;
        }

        final CppCauldronTileEntity tile = (CppCauldronTileEntity) world.getTileEntity(pos.chunkPosX, pos.chunkPosY, pos.chunkPosZ);

        final EntityPlayer player = event.entityPlayer;
        final ItemStack itemHold = player.getHeldItem();

        if (Objects.isNull(itemHold)) {
            if (!player.isSneaking()) {
                return;
            }
            final List<ItemStack> items = PotMod.getItemFromPot(tile);
            if (items.isEmpty()) {
                Util.sendToPlayer(player, "锅里没有任何食材！");
                event.setCanceled(true);
                return;
            }
            final StringBuilder builder = new StringBuilder();
            builder.append("看来现在锅里有: ");
            items.stream()
                    .map(ItemStack::getDisplayName)
                    .map(it -> it + ";")
                    .forEach(builder::append);
            Util.sendToPlayer(player, builder.toString());
            event.setCanceled(true);
            return;
        }

        if (itemHold.getItem() == Items.water_bucket) {
            return;
        }

        event.setCanceled(true);

        if (itemHold.getItem() == Items.bowl) {
            final ItemStack output = PotMod.findRecipeWithBowl(tile);
            if (Objects.nonNull(output)) {
                getFoodStew(tile, player, itemHold, output);
            }
            return;
        }

        final ItemStack output = PotMod.findRecipeWithOther(tile, itemHold);
        if (Objects.nonNull(output)) {
            getFoodStew(tile, player, itemHold, output);
            return;
        }

        if (PotMod.canPutIntoPot(tile, itemHold)) {
            PotMod.addItemToPot(tile, itemHold, player);
        }
    }

    private void getFoodStew(final CppCauldronTileEntity tile, final EntityPlayer player,
                             final ItemStack itemHold, final ItemStack output) {
        tile.getWorldObj().playSoundAtEntity(player, "random.splash", 0.7F, 0.8F);

        tile.decrease(1);
        if (tile.isEmpty()) {
            PotMod.cleanFoods(tile);
        }

        if (!player.capabilities.isCreativeMode) {
            itemHold.stackSize--;
        }

        PotMod.givePlayerItemStack(output, player);
        player.inventoryContainer.detectAndSendChanges();
        PotMod.syncTile(tile);
    }
}
