package radon.jujutsu_kaisen.client.gui.screen;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.NotNull;
import radon.jujutsu_kaisen.JujutsuKaisen;
import radon.jujutsu_kaisen.capability.data.sorcerer.ISorcererData;
import radon.jujutsu_kaisen.capability.data.sorcerer.SorcererDataHandler;
import net.minecraft.ChatFormatting;
import net.minecraft.util.FormattedCharSequence;
import radon.jujutsu_kaisen.construction.ConstructionEntry;
import radon.jujutsu_kaisen.construction.ConstructionFavorite;
import radon.jujutsu_kaisen.construction.ConstructionHandler;
import radon.jujutsu_kaisen.network.PacketHandler;
import radon.jujutsu_kaisen.network.packet.c2s.ConstructItemC2SPacket;
import radon.jujutsu_kaisen.network.packet.c2s.SetConstructionFavoritesC2SPacket;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class ConstructionScreen extends Screen {
    private static final int WIDTH = 256;
    private static final int HEIGHT = 222;

    private static final int COLUMNS = 9;
    private static final int ROWS = 6;

    private static final int SLOT = 18;

    private static final int ENCHANT_ROWS = 7;
    private static final int ENCHANT_HEIGHT = 14;

    private enum Filter {
        ALL,
        AFFORDABLE,
        FAVORITES
    }

    private final Map<ConstructionEntry, Float> catalogue;
    private final Map<Enchantment, Integer> learned;
    private final Map<Enchantment, Float> enchantmentPrices;

    private final List<ConstructionEntry> visible = new ArrayList<>();
    private final List<ConstructionFavorite> favorites = new ArrayList<>();

    private final List<Enchantment> applicable = new ArrayList<>();
    private final Map<Enchantment, Integer> chosen = new LinkedHashMap<>();

    private EditBox search;
    private AbstractWidget filterButton;
    private AbstractWidget amountSlider;
    private AbstractWidget backButton;
    private AbstractWidget constructButton;

    private Filter filter = Filter.ALL;

    private ConstructionEntry selected;

    private int left;
    private int top;
    private int scroll;
    private int enchantScroll;
    private int amount = 1;
    private int hovered = -1;
    private int hoveredEnchantment = -1;

    public ConstructionScreen(Map<ConstructionEntry, Float> catalogue, Map<Enchantment, Integer> learned, Map<Enchantment, Float> prices) {
        super(Component.translatable(String.format("gui.%s.construction", JujutsuKaisen.MOD_ID)));

        this.catalogue = catalogue;
        this.learned = learned;
        this.enchantmentPrices = prices;
    }

    @Override
    protected void init() {
        super.init();

        this.left = (this.width - WIDTH) / 2;
        this.top = (this.height - HEIGHT) / 2;

        this.favorites.clear();
        this.favorites.addAll(this.data().getFavoriteItems());

        this.search = new EditBox(this.font, this.left + 8, this.top + 18, WIDTH - 16, 16,
                Component.translatable(String.format("gui.%s.construction_search", JujutsuKaisen.MOD_ID)));
        this.search.setHint(Component.translatable(String.format("gui.%s.construction_search", JujutsuKaisen.MOD_ID)));
        this.search.setResponder(ignored -> {
            this.scroll = 0;
            this.refresh();
        });
        this.addRenderableWidget(this.search);

        this.filterButton = this.addRenderableWidget(Button.builder(this.filterName(), button -> {
            this.filter = Filter.values()[(this.filter.ordinal() + 1) % Filter.values().length];
            this.scroll = 0;
            this.refresh();
            button.setMessage(this.filterName());
        }).bounds(this.left + 8, this.top + HEIGHT - 48, 80, 20).build());

        this.amountSlider = this.addRenderableWidget(new AmountSlider(this.left + 92, this.top + HEIGHT - 48, WIDTH - 100, 20));

        this.backButton = this.addRenderableWidget(Button.builder(
                Component.translatable(String.format("gui.%s.construction_back", JujutsuKaisen.MOD_ID)),
                button -> this.select(null)).bounds(this.left + 8, this.top + HEIGHT - 48, 80, 20).build());

        this.constructButton = this.addRenderableWidget(Button.builder(
                Component.translatable(String.format("gui.%s.construction_construct", JujutsuKaisen.MOD_ID)),
                button -> this.construct()).bounds(this.left + 92, this.top + HEIGHT - 48, WIDTH - 100, 20).build());

        this.select(this.selected);
        this.refresh();
    }

    private class AmountSlider extends AbstractSliderButton {
        public AmountSlider(int x, int y, int width, int height) {
            super(x, y, width, height, Component.empty(), 0.0D);

            this.updateMessage();
        }

        @Override
        protected void updateMessage() {
            this.setMessage(Component.translatable(String.format("gui.%s.construction_amount", JujutsuKaisen.MOD_ID),
                    ConstructionScreen.this.amount));
        }

        @Override
        protected void applyValue() {
            ConstructionScreen.this.amount = 1 + (int) Math.round(this.value * 63.0D);
        }
    }

    private ISorcererData data() {
        assert this.minecraft != null;
        assert this.minecraft.player != null;

        return this.minecraft.player.getCapability(SorcererDataHandler.INSTANCE).resolve().orElseThrow();
    }

    private Component filterName() {
        return Component.translatable(String.format("gui.%s.construction_filter_%s", JujutsuKaisen.MOD_ID,
                this.filter.name().toLowerCase(Locale.ROOT)));
    }

    private int favoriteIndex(ConstructionEntry entry) {
        for (int i = 0; i < this.favorites.size(); i++) {
            if (this.favorites.get(i).getEntry().equals(entry)) return i;
        }
        return -1;
    }

    private void toggleFavorite(ConstructionEntry entry) {
        int index = this.favoriteIndex(entry);

        if (index != -1) {
            this.favorites.remove(index);
        } else if (this.favorites.size() < ISorcererData.MAX_FAVORITE_ITEMS) {
            this.favorites.add(new ConstructionFavorite(entry, this.amount));
        } else {
            return;
        }

        PacketHandler.sendToServer(new SetConstructionFavoritesC2SPacket(new ArrayList<>(this.favorites)));

        if (this.filter == Filter.FAVORITES) this.refresh();
    }

    private void select(ConstructionEntry entry) {
        this.selected = entry;

        this.chosen.clear();
        this.applicable.clear();

        this.enchantScroll = 0;

        if (entry != null) {
            ItemStack stack = entry.toStack(1);

            for (Enchantment enchantment : this.learned.keySet()) {
                if (!enchantment.canEnchant(stack)) continue;

                this.applicable.add(enchantment);
            }

            this.applicable.sort(Comparator.comparing(enchantment -> enchantment.getFullname(1).getString()));
        }

        boolean catalogue = entry == null;

        this.search.visible = catalogue;
        this.search.setVisible(catalogue);
        this.search.setFocused(catalogue);
        this.filterButton.visible = catalogue;
        this.amountSlider.visible = catalogue;

        this.backButton.visible = !catalogue;
        this.constructButton.visible = !catalogue;

        if (catalogue) {
            this.setInitialFocus(this.search);
        }
    }

    private void refresh() {
        this.visible.clear();

        String query = this.search == null ? "" : this.search.getValue().toLowerCase(Locale.ROOT).trim();

        float energy = this.data().getEnergy();

        for (Map.Entry<ConstructionEntry, Float> entry : this.catalogue.entrySet()) {
            if (this.filter == Filter.AFFORDABLE && entry.getValue() > energy) continue;
            if (this.filter == Filter.FAVORITES && this.favoriteIndex(entry.getKey()) == -1) continue;

            if (!query.isEmpty()) {
                String name = entry.getKey().toStack(1).getHoverName().getString().toLowerCase(Locale.ROOT);

                if (!name.contains(query)) continue;
            }
            this.visible.add(entry.getKey());
        }

        this.visible.sort(Comparator.comparing((ConstructionEntry entry) -> this.catalogue.getOrDefault(entry, 0.0F))
                .thenComparing(entry -> entry.toStack(1).getHoverName().getString()));

        this.scroll = Math.max(0, Math.min(this.scroll, Math.max(0, this.rows() - ROWS)));
    }

    private int rows() {
        return (this.visible.size() + COLUMNS - 1) / COLUMNS;
    }

    private int gridLeft() {
        return this.left + (WIDTH - COLUMNS * SLOT) / 2;
    }

    private int gridTop() {
        return this.top + 40;
    }

    private boolean conflicts(Enchantment enchantment) {
        for (Map.Entry<Enchantment, Integer> entry : this.chosen.entrySet()) {
            if (entry.getKey() == enchantment) continue;
            if (entry.getValue() <= 0) continue;
            if (!entry.getKey().isCompatibleWith(enchantment)) return true;
        }
        return false;
    }

    private float enchantmentCost(Enchantment enchantment, int level) {
        return this.enchantmentPrices.getOrDefault(enchantment, 0.0F) * level * level;
    }

    private float total() {
        if (this.selected == null) return 0.0F;

        float price = this.catalogue.getOrDefault(this.selected, 0.0F);

        for (Map.Entry<Enchantment, Integer> entry : this.chosen.entrySet()) {
            price += this.enchantmentCost(entry.getKey(), entry.getValue());
        }
        return price;
    }

    private ItemStack preview() {
        ItemStack stack = this.selected.toStack(1);

        for (Map.Entry<Enchantment, Integer> entry : this.chosen.entrySet()) {
            if (entry.getValue() <= 0) continue;

            stack.enchant(entry.getKey(), entry.getValue());
        }
        return stack;
    }

    private void construct() {
        if (this.selected == null) return;

        Map<ResourceLocation, Integer> enchantments = new LinkedHashMap<>();

        for (Map.Entry<Enchantment, Integer> entry : this.chosen.entrySet()) {
            if (entry.getValue() <= 0) continue;

            ResourceLocation key = ForgeRegistries.ENCHANTMENTS.getKey(entry.getKey());

            if (key == null) continue;

            enchantments.put(key, entry.getValue());
        }

        PacketHandler.sendToServer(new ConstructItemC2SPacket(this.selected,
                enchantments.isEmpty() ? this.amount : 1, enchantments));

        this.select(null);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        int step = (int) Math.signum(delta);

        if (this.selected == null) {
            this.scroll = Math.max(0, Math.min(Math.max(0, this.rows() - ROWS), this.scroll - step));
        } else {
            this.enchantScroll = Math.max(0, Math.min(Math.max(0, this.applicable.size() - ENCHANT_ROWS), this.enchantScroll - step));
        }
        return true;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (this.selected == null) {
            if (this.hovered >= 0 && this.hovered < this.visible.size()) {
                ConstructionEntry entry = this.visible.get(this.hovered);

                if (hasControlDown()) {
                    this.toggleFavorite(entry);

                    return true;
                }

                if (button == 1) {
                    this.select(entry);

                    return true;
                }

                if (button == 0) {
                    int count = hasShiftDown() ? entry.getItem().getMaxStackSize() : this.amount;

                    PacketHandler.sendToServer(new ConstructItemC2SPacket(entry, count, Map.of()));

                    return true;
                }
            }
        } else if (this.hoveredEnchantment >= 0 && this.hoveredEnchantment < this.applicable.size()) {
            Enchantment enchantment = this.applicable.get(this.hoveredEnchantment);

            int level = this.chosen.getOrDefault(enchantment, 0);
            int max = this.learned.getOrDefault(enchantment, 0);

            if (button == 0) {
                if (this.conflicts(enchantment)) return true;

                if (level < max) {
                    this.chosen.put(enchantment, level + 1);
                }
            } else if (button == 1) {
                if (level <= 1) {
                    this.chosen.remove(enchantment);
                } else {
                    this.chosen.put(enchantment, level - 1);
                }
            }
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public void render(@NotNull GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics);

        graphics.fill(this.left, this.top, this.left + WIDTH, this.top + HEIGHT, 0xD0101018);
        graphics.renderOutline(this.left, this.top, WIDTH, HEIGHT, 0xFF5A4FA0);

        float energy = this.data().getEnergy();

        if (this.selected == null) {
            this.renderCatalogue(graphics, mouseX, mouseY, energy);
        } else {
            this.renderEnchantments(graphics, mouseX, mouseY, energy);
        }

        super.render(graphics, mouseX, mouseY, partialTick);

        if (this.selected == null && this.hovered != -1) {
            ConstructionEntry entry = this.visible.get(this.hovered);

            List<Component> lines = new ArrayList<>(getTooltipFromItem(this.minecraft, entry.toStack(1)));

            float price = this.catalogue.getOrDefault(entry, 0.0F);

            lines.add(Component.translatable(String.format("gui.%s.construction_price", JujutsuKaisen.MOD_ID),
                    Math.round(price)));

            float required = ConstructionHandler.experienceToMake(price);

            if (required > this.data().getExperience()) {
                lines.add(Component.translatable(String.format("gui.%s.construction_experience", JujutsuKaisen.MOD_ID),
                        Math.round(required), Math.round(this.data().getExperience())).withStyle(ChatFormatting.RED));
            }

            int index = this.favoriteIndex(entry);

            if (index != -1) {
                lines.add(Component.translatable(String.format("gui.%s.construction_favorite_slot", JujutsuKaisen.MOD_ID),
                        index + 1, this.favorites.get(index).getCount()));
            }

            graphics.renderComponentTooltip(this.font, lines, mouseX, mouseY);
        }
    }

    private void renderCatalogue(GuiGraphics graphics, int mouseX, int mouseY, float energy) {
        graphics.drawString(this.font, this.title, this.left + 8, this.top + 6, 0xFFE0D8FF);

        this.hovered = -1;

        int gridLeft = this.gridLeft();
        int gridTop = this.gridTop();

        for (int row = 0; row < ROWS; row++) {
            for (int column = 0; column < COLUMNS; column++) {
                int index = (this.scroll + row) * COLUMNS + column;

                int x = gridLeft + column * SLOT;
                int y = gridTop + row * SLOT;

                graphics.fill(x, y, x + SLOT - 2, y + SLOT - 2, 0x40FFFFFF);

                if (index >= this.visible.size()) continue;

                ConstructionEntry entry = this.visible.get(index);
                float price = this.catalogue.getOrDefault(entry, 0.0F);

                if (this.favoriteIndex(entry) != -1) {
                    graphics.fill(x, y, x + SLOT - 2, y + SLOT - 2, 0x60FFD700);
                }

                graphics.renderItem(entry.toStack(1), x, y);

                if (price > energy) {
                    graphics.fill(x, y, x + SLOT - 2, y + SLOT - 2, 0x90200000);
                }

                if (mouseX >= x && mouseX < x + SLOT - 2 && mouseY >= y && mouseY < y + SLOT - 2) {
                    this.hovered = index;

                    graphics.fill(x, y, x + SLOT - 2, y + SLOT - 2, 0x50FFFFFF);
                }
            }
        }

        graphics.drawString(this.font, Component.translatable(String.format("gui.%s.construction_energy", JujutsuKaisen.MOD_ID),
                Math.round(energy)), this.left + 8, this.top + HEIGHT - 24, 0xFF9FE0FF);

        if (this.hovered != -1) {
            ConstructionEntry entry = this.visible.get(this.hovered);
            float price = this.catalogue.getOrDefault(entry, 0.0F);
            int count = hasShiftDown() ? entry.getItem().getMaxStackSize() : this.amount;

            graphics.drawString(this.font, Component.translatable(String.format("gui.%s.construction_cost", JujutsuKaisen.MOD_ID),
                            Math.round(price * count), count), this.left + 8, this.top + HEIGHT - 14,
                    price * count <= energy ? 0xFFA0FFA0 : 0xFFFF8080);
        } else {
            graphics.drawString(this.font, Component.translatable(String.format("gui.%s.construction_hint", JujutsuKaisen.MOD_ID)),
                    this.left + 8, this.top + HEIGHT - 14, 0xFF808090);
        }
    }

    private void renderEnchantments(GuiGraphics graphics, int mouseX, int mouseY, float energy) {
        ItemStack preview = this.preview();

        graphics.renderItem(preview, this.left + 8, this.top + 6);
        graphics.drawString(this.font, preview.getHoverName(), this.left + 30, this.top + 10, 0xFFE0D8FF);

        this.hoveredEnchantment = -1;

        int listLeft = this.left + 8;
        int listTop = this.top + 30;
        int listWidth = WIDTH - 16;

        if (this.applicable.isEmpty()) {
            List<FormattedCharSequence> wrapped = this.font.split(Component.translatable(String.format("gui.%s.construction_no_enchantments", JujutsuKaisen.MOD_ID)), listWidth - 4);

            for (int line = 0; line < wrapped.size(); line++) {
                graphics.drawString(this.font, wrapped.get(line), listLeft + 2, listTop + 4 + line * 10, 0xFF808090);
            }
        }

        for (int row = 0; row < ENCHANT_ROWS; row++) {
            int index = this.enchantScroll + row;

            if (index >= this.applicable.size()) break;

            Enchantment enchantment = this.applicable.get(index);

            int y = listTop + row * ENCHANT_HEIGHT;

            boolean blocked = this.conflicts(enchantment);
            boolean hover = mouseX >= listLeft && mouseX < listLeft + listWidth && mouseY >= y && mouseY < y + ENCHANT_HEIGHT - 1;

            if (hover) {
                this.hoveredEnchantment = index;

                graphics.fill(listLeft, y, listLeft + listWidth, y + ENCHANT_HEIGHT - 1, 0x40FFFFFF);
            }

            int level = this.chosen.getOrDefault(enchantment, 0);
            int max = this.learned.getOrDefault(enchantment, 0);

            int colour = blocked ? 0xFF704040 : level > 0 ? 0xFFA0FFA0 : 0xFFD0D0E0;

            graphics.drawString(this.font, enchantment.getFullname(Math.max(1, level)), listLeft + 2, y + 2, colour);

            Component right = level > 0
                    ? Component.translatable(String.format("gui.%s.construction_enchantment_cost", JujutsuKaisen.MOD_ID),
                            Math.round(this.enchantmentCost(enchantment, level)))
                    : Component.translatable(String.format("gui.%s.construction_enchantment_max", JujutsuKaisen.MOD_ID), max);

            graphics.drawString(this.font, right, listLeft + listWidth - this.font.width(right) - 2, y + 2, colour);
        }

        float total = this.total();

        graphics.drawString(this.font, Component.translatable(String.format("gui.%s.construction_energy", JujutsuKaisen.MOD_ID),
                Math.round(energy)), this.left + 8, this.top + HEIGHT - 24, 0xFF9FE0FF);

        graphics.drawString(this.font, Component.translatable(String.format("gui.%s.construction_total", JujutsuKaisen.MOD_ID),
                        Math.round(total)), this.left + 8, this.top + HEIGHT - 14,
                total <= energy ? 0xFFA0FFA0 : 0xFFFF8080);

        graphics.drawString(this.font, Component.translatable(String.format("gui.%s.construction_enchant_hint", JujutsuKaisen.MOD_ID)),
                this.left + 100, this.top + HEIGHT - 14, 0xFF808090);
    }
}
