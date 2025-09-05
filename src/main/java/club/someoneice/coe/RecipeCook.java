package club.someoneice.coe;

import club.someoneice.pineapplepsychic.util.MatchUtil;
import club.someoneice.pineapplepsychic.util.Util;
import club.someoneice.togocup.tags.Ingredient;
import com.google.common.collect.ImmutableList;
import net.minecraft.item.ItemStack;

import java.util.Collection;
import java.util.function.Supplier;

public class RecipeCook {
    public final ImmutableList<Ingredient> ingredients;
    public final ItemStack bowl;
    public final Supplier<ItemStack> output;

    public RecipeCook(ImmutableList<Ingredient> ingredients,  ItemStack bowl, Supplier<ItemStack> output) {
        this.ingredients = ingredients;
        this.bowl = bowl;
        this.output = output;
    }

    public boolean match(Collection<ItemStack> stacks, ItemStack bowl) {
        return Util.itemStackEquals(this.bowl, bowl) && MatchUtil.matchRecipe(ingredients, ImmutableList.copyOf(stacks));
    }

    public ItemStack getOutput() {
        return output.get();
    }
}
