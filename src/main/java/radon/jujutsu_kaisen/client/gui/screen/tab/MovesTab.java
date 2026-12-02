package radon.jujutsu_kaisen.client.gui.screen.tab;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.ObjectSelectionList;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.Items;
import radon.jujutsu_kaisen.JujutsuKaisen;
import radon.jujutsu_kaisen.ability.JJKAbilities;
import radon.jujutsu_kaisen.ability.MenuType;
import radon.jujutsu_kaisen.ability.base.Ability;
import radon.jujutsu_kaisen.client.ability.AbilityKeybinds;
import radon.jujutsu_kaisen.client.gui.screen.JujutsuScreen;
import radon.jujutsu_kaisen.client.gui.screen.widget.AbilityListWidget;

import javax.annotation.Nullable;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Function;

public class MovesTab extends JJKTab {
    private static final Component TITLE = Component.translatable(String.format("gui.%s.moves", JujutsuKaisen.MOD_ID));
    private static final ResourceLocation BACKGROUND = new ResourceLocation("textures/gui/advancements/backgrounds/stone.png");

    private static final Set<MenuType> MENUS = EnumSet.of(MenuType.RADIAL, MenuType.J2TSU, MenuType.DOMAIN);

    private static final int LIST_WIDTH = 144;
    private static final int LIST_HEIGHT = 85;
    private static final int DETAIL_OFFSET = 154;
    private static final int DETAIL_WIDTH = 72;

    private static final int BIND_OFFSET = 52;
    private static final int BIND_HEIGHT = 20;

    @Nullable
    private AbilityListWidget.Entry selected;

    @Nullable
    private Button bind;

    private boolean listening;

    public MovesTab(Minecraft minecraft, JujutsuScreen screen, JJKTabType type, int index, int page) {
        super(minecraft, screen, type, index, page, Items.IRON_SWORD.getDefaultInstance(), TITLE, BACKGROUND, false);
    }

    public void setSelected(AbilityListWidget.Entry entry) {
        this.selected = entry;
        this.listening = false;
        this.refreshBind();
    }

    public boolean isListening() {
        return this.listening && this.selected != null;
    }

    private void refreshBind() {
        if (this.bind == null) return;

        this.bind.visible = this.selected != null;

        if (this.selected == null) return;

        if (this.listening) {
            this.bind.setMessage(Component.translatable(String.format("gui.%s.moves.listening", JujutsuKaisen.MOD_ID))
                    .withStyle(ChatFormatting.YELLOW));
            return;
        }

        InputConstants.Key key = AbilityKeybinds.get(this.selected.get());

        Component name = key == null ? Component.translatable(String.format("gui.%s.moves.unbound", JujutsuKaisen.MOD_ID)) : key.getDisplayName();

        this.bind.setMessage(Component.translatable(String.format("gui.%s.moves.key", JujutsuKaisen.MOD_ID), name));
    }

    @Override
    public void keyPressed(int pKeyCode, int pScanCode, int pModifiers) {
        if (!this.isListening()) return;

        if (pKeyCode == InputConstants.KEY_ESCAPE) {
            AbilityKeybinds.set(this.selected.get(), null);
        } else {
            AbilityKeybinds.set(this.selected.get(), InputConstants.getKey(pKeyCode, pScanCode));
        }
        this.listening = false;
        this.refreshBind();
    }

    public <T extends ObjectSelectionList.Entry<T>> void buildMoveList(Consumer<T> consumer, Function<Ability, T> result) {
        if (this.minecraft.player == null) return;

        for (Ability ability : JJKAbilities.getAbilities(this.minecraft.player)) {
            if (!MENUS.contains(ability.getMenuType())) continue;

            consumer.accept(result.apply(ability));
        }
    }

    @Override
    public void drawContents(GuiGraphics pGuiGraphics, int pX, int pY) {
        super.drawContents(pGuiGraphics, pX, pY);

        int i = (this.screen.width - JujutsuScreen.WINDOW_WIDTH) / 2;
        int j = (this.screen.height - JujutsuScreen.WINDOW_HEIGHT) / 2;

        int xOffset = i + (JujutsuScreen.WINDOW_WIDTH - JujutsuScreen.WINDOW_INSIDE_WIDTH);
        int yOffset = j + (JujutsuScreen.WINDOW_HEIGHT - JujutsuScreen.WINDOW_INSIDE_HEIGHT);

        pGuiGraphics.drawString(this.minecraft.font, Component.translatable(String.format("gui.%s.moves.list", JujutsuKaisen.MOD_ID)),
                xOffset, yOffset, 16777215, true);
        pGuiGraphics.drawString(this.minecraft.font, Component.translatable(String.format("gui.%s.moves.selected", JujutsuKaisen.MOD_ID)),
                xOffset + DETAIL_OFFSET, yOffset, 16777215, true);

        if (this.selected == null) return;

        List<FormattedCharSequence> lines = this.minecraft.font.split(this.selected.get().getName(), DETAIL_WIDTH);

        int y = yOffset + this.minecraft.font.lineHeight + 3;

        for (FormattedCharSequence line : lines) {
            pGuiGraphics.drawString(this.minecraft.font, line, xOffset + DETAIL_OFFSET, y, 0xAAAAAA, false);
            y += this.minecraft.font.lineHeight;
        }
    }

    @Override
    public void addWidgets() {
        if (this.minecraft.player == null) return;

        int i = (this.screen.width - JujutsuScreen.WINDOW_WIDTH) / 2;
        int j = (this.screen.height - JujutsuScreen.WINDOW_HEIGHT) / 2;

        int xOffset = i + (JujutsuScreen.WINDOW_WIDTH - JujutsuScreen.WINDOW_INSIDE_WIDTH);
        int yOffset = j + (JujutsuScreen.WINDOW_HEIGHT - JujutsuScreen.WINDOW_INSIDE_HEIGHT);

        this.addRenderableWidget(new AbilityListWidget(this::buildMoveList, this::setSelected, this.minecraft, LIST_WIDTH, LIST_HEIGHT,
                xOffset, yOffset + this.minecraft.font.lineHeight + 1));

        this.bind = Button.builder(Component.empty(), pButton -> {
            if (this.selected == null) return;

            this.listening = !this.listening;
            this.refreshBind();
        }).size(DETAIL_WIDTH, BIND_HEIGHT).pos(xOffset + DETAIL_OFFSET, yOffset + BIND_OFFSET).build();
        this.addRenderableWidget(this.bind);

        this.listening = false;
        this.refreshBind();
    }
}
