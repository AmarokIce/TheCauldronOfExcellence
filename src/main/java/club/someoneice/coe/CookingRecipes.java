package club.someoneice.coe;

import club.someoneice.togocup.tags.Ingredient;
import com.google.common.collect.*;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.PotionEffect;

import javax.annotation.Nullable;
import java.util.*;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Supplier;
import java.util.stream.Collectors;

public final class CookingRecipes {
    private CookingRecipes() {}

    static Set<ItemStack> SET_ITEM_CAN_PUT = Sets.newHashSet();
    static Map<ItemStack, Set<PotionEffect>> SET_POTION_EFFECTS = Maps.newHashMap();

    private static final CopyOnWriteArrayList<RecipeCook> RECIPES = Lists.newCopyOnWriteArrayList();

    public static void addRecipe(Supplier<ItemStack> output, ItemStack bowl, Ingredient... input) {
        Arrays.stream(input).flatMap(it -> it.getObj().stream()).forEach(SET_ITEM_CAN_PUT::add);
        RECIPES.add(new RecipeCook(ImmutableList.copyOf(input), bowl, output));
    }

    public static void addRecipe(Supplier<ItemStack> output, ItemStack bowl, ItemStack... input) {
        SET_ITEM_CAN_PUT.addAll(Arrays.asList(input));
        RECIPES.add(new RecipeCook(ImmutableList.copyOf(Arrays.stream(input)
                .map(Ingredient::new).collect(Collectors.toList())), bowl, output));
    }

    public static void addRecipe(Supplier<ItemStack> output, ItemStack bowl, Collection<ItemStack> input) {
        SET_ITEM_CAN_PUT.addAll(input);
        RECIPES.add(new RecipeCook(ImmutableList.copyOf(input.stream()
                .map(Ingredient::new).collect(Collectors.toList())), bowl, output));
    }

    public static void addRecipe(Item output, Item bowl, Item... input) {
        Arrays.stream(input).map(ItemStack::new).forEach(SET_ITEM_CAN_PUT::add);
        RECIPES.add(new RecipeCook(ImmutableList.copyOf(Arrays.stream(input)
                .map(Ingredient::new).collect(Collectors.toList())), new ItemStack(bowl), () -> new ItemStack(output)));
    }

    public static void addRecipe(Item output, Item bowl, ItemStack... input) {
        SET_ITEM_CAN_PUT.addAll(Arrays.asList(input));
        RECIPES.add(new RecipeCook(ImmutableList.copyOf(Arrays.stream(input)
                .map(Ingredient::new).collect(Collectors.toList())), new ItemStack(bowl), () -> new ItemStack(output)));
    }

    public static Set<RecipeCook> getRecipes() {
        return ImmutableSet.copyOf(RECIPES);
    }

    public static class CustomStewBuilder {
        int hunger = 0;
        float saturation = 0;
        int maxStack = 1;
        int maxUsage = 1;
        boolean isDrink = true;
        final Set<PotionEffect> effects = Sets.newHashSet();
        @Nullable ItemStack craftingItem = null;
        @Nullable ItemStack icon = null;
        @Nullable String name = null;

        public CustomStewBuilder() {}

        public CustomStewBuilder setHunger(int hunger) {
            this.hunger = hunger;
            return this;
        }

        public CustomStewBuilder setSaturation(float saturation) {
            this.saturation = saturation;
            return this;
        }

        public CustomStewBuilder setMaxStack(int maxStack) {
            this.maxStack = maxStack;
            return this;
        }

        public CustomStewBuilder setMaxUsage(int maxUsage) {
            this.maxUsage = maxUsage;
            return this;
        }

        public CustomStewBuilder isDrink() {
            this.isDrink = true;
            return this;
        }

        public CustomStewBuilder setCraftingItem(ItemStack craftingItem) {
            this.craftingItem = craftingItem;
            return this;
        }

        public CustomStewBuilder setIcon(ItemStack icon) {
            this.icon = icon;
            return this;
        }

        public CustomStewBuilder addEffect(PotionEffect effect) {
            this.effects.add(effect);
            return this;
        }

        public CustomStewBuilder setName(String name) {
            this.name = name;
            return this;
        }

        public int getHunger() {
            return hunger;
        }

        public float getSaturation() {
            return saturation;
        }

        public int getMaxStack() {
            return maxStack;
        }

        public int getMaxUsage() {
            return maxUsage;
        }

        public boolean getIsDrink() {
            return isDrink;
        }

        public Set<PotionEffect> getEffects() {
            return ImmutableSet.copyOf(effects);
        }

        @Nullable
        public ItemStack getCraftingItem() {
            return craftingItem;
        }

        @Nullable
        public ItemStack getIcon() {
            return icon;
        }

        @Nullable
        public String getName() {
            return name;
        }

        public ItemStack build() {
            return ItemFoodStew.createCustomFoodStack(
                    this.hunger, this.saturation,
                    this.maxStack, this.maxUsage, this.isDrink,
                    this.effects.toArray(new PotionEffect[0]),
                    this.craftingItem, this.icon, this.name);
        }

        @Override
        public boolean equals(Object o) {
            if (o == null || getClass() != o.getClass()) return false;
            CustomStewBuilder that = (CustomStewBuilder) o;
            return getHunger() == that.getHunger()
                    && Float.compare(this.getSaturation(), that.getSaturation()) == 0
                    && this.getMaxStack() == that.getMaxStack()
                    && this.getMaxUsage() == that.getMaxUsage()
                    && this.getIsDrink() == that.getIsDrink()
                    && Objects.equals(this.getEffects(), that.getEffects())
                    && Objects.equals(this.getCraftingItem(), that.getCraftingItem())
                    && Objects.equals(this.getIcon(), that.getIcon())
                    && Objects.equals(this.getName(), that.getName());
        }

        @Override
        public int hashCode() {
            return Objects.hash(
                    this.getHunger(), this.getSaturation(), this.getMaxStack(),
                    this.getMaxUsage(), this.getIsDrink(), this.getEffects(),
                    this.getCraftingItem(), this.getIcon(), this.getName()
            );
        }
    }
}
