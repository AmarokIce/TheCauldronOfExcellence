package club.someoneice.coe.mixin;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Objects;

@Mixin(TileEntity.class)
public final class MixinTileEntity {
    @Unique
    private NBTTagCompound potMod$NBTTagCompound;

    @Inject(method = "readFromNBT", at = @At("HEAD"))
    public void readFromNBT(NBTTagCompound tagCompound, CallbackInfo ci) {
        this.potMod$NBTTagCompound = tagCompound.getCompoundTag("potModNBTTagCompound");
    }

    @Inject(method = "writeToNBT", at = @At("HEAD"))
    public void writeToNBT(NBTTagCompound tagCompound, CallbackInfo ci) {
        if (Objects.isNull(this.potMod$NBTTagCompound)) {
            this.potMod$NBTTagCompound = new  NBTTagCompound();
        }
        tagCompound.setTag("potModNBTTagCompound", this.potMod$NBTTagCompound);
    }
}
