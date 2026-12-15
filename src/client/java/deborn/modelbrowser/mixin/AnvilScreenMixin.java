package deborn.modelbrowser.mixin;

import net.minecraft.client.gui.components.inventory.SlotWidget;
import net.minecraft.client.gui.screens.inventory.ItemCombinerScreen;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import deborn.modelbrowser.config.ModConfig;
import deborn.modelbrowser.gui.ModelBrowserWidget;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.ImageButton;
import net.minecraft.client.gui.components.WidgetSprites;
import net.minecraft.client.gui.screens.inventory.AnvilScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.inventory.AbstractContainerMenu;

import java.util.ArrayList;
import java.util.List;

@Mixin(value = AnvilScreen.class)
public abstract class AnvilScreenMixin extends ItemCombinerScreen<AnvilMenu> {

    @Shadow
    private EditBox name;

    @Unique
    private ImageButton toggleButton;
    @Unique
    private ModelBrowserWidget modelBrowserWidget;
    @Unique
    private static final WidgetSprites RECIPE_BUTTON_TEXTURES = new WidgetSprites(
            Identifier.withDefaultNamespace("icon/search"));
    @Unique
    private static final int UI_SHIFT_AMOUNT = 77;

    public AnvilScreenMixin(AnvilMenu menu, Inventory inventory, Component title, Identifier menuResource) {
        super(menu, inventory, title, menuResource);
    }

    @Unique
    private int getTop() {
        return (this.height - 166) / 2;
    }

    @Unique
    private int getLeft() {
        return (this.width - 176) / 2;
    }

    @Shadow
    protected abstract void subInit();

    @Inject(method = "subInit", at = @At("TAIL"))
    private void setMaxLength(CallbackInfo ci) {
        this.name.setMaxLength(1024);
    }

    @Inject(method = "subInit", at = @At("TAIL"))
    private void setupUI(CallbackInfo ci) {
        if (ModConfig.INSTANCE != null && !ModConfig.INSTANCE.showAnvilScreenTab) {
            return;
        }
        modelBrowserWidget = new ModelBrowserWidget(minecraft, this.width, this.height);
        modelBrowserWidget.initialize();

        name.setWidth(86);
        toggleButton = new ImageButton(
                this.getLeft() + 154,
                this.getTop() + 22,
                12, 12,
                RECIPE_BUTTON_TEXTURES,
                b -> toggleModelBrowser(),
                Component.translatable("modelbrowser.open_menu"));
        addRenderableWidget(toggleButton);

        if (modelBrowserWidget.isOpen()) {
            shiftUI();
        }
    }

    @Unique
    private void toggleModelBrowser() {
        modelBrowserWidget.toggle();
        shiftUI();
    }

    @Unique
    private void shiftUI() {
        int dir = modelBrowserWidget.isOpen() ? UI_SHIFT_AMOUNT : -UI_SHIFT_AMOUNT;

        List<SlotWidget> widgets = new ArrayList<>();
        for (Slot slot : menu.slots) {
            widgets.add(new SlotWidget(slot, minecraft, imageWidth, leftPos + dir, topPos, SlotWidget.defaultTooltip(minecraft)));
        }
        setSlotWidgets(widgets);

        HandledScreenAccessor acc = (HandledScreenAccessor) this;
        acc.setX(acc.getX() + dir);
        name.setX(name.getX() + dir);
        toggleButton.setX(toggleButton.getX() + dir);
    }

    @Override
    public boolean keyPressed(KeyEvent input) {
        if (modelBrowserWidget == null || !modelBrowserWidget.isOpen())
            return super.keyPressed(input);
        if (input.isEscape()) {
            Minecraft client = Minecraft.getInstance();
            if (client != null && client.player != null) {
                client.player.closeContainer();
            }
            return true;
        }

        if (modelBrowserWidget.getSearchField().canConsumeInput()) {
            modelBrowserWidget.getSearchField().keyPressed(input);
            return true;
        }
        return super.keyPressed(input);
    }

    @Inject(method = "extractBackground", at = @At("TAIL"))
    private void drawShiftedRecipeBook(GuiGraphicsExtractor ctx, CallbackInfo ci) {
        if (modelBrowserWidget == null || !modelBrowserWidget.isOpen())
            return;
        modelBrowserWidget.drawBackground(ctx);
    }

    @Inject(method = "extractLabels", at = @At("TAIL"))
    private void drawModelGrid(GuiGraphicsExtractor ctx, CallbackInfo ci) {
        if (modelBrowserWidget == null || !modelBrowserWidget.isOpen())
            return;
        modelBrowserWidget.drawForeground(ctx);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent click, boolean doubled) {
        if (modelBrowserWidget == null || !modelBrowserWidget.isOpen())
            return super.mouseClicked(click, doubled);

        HandledScreenAccessor acc = (HandledScreenAccessor) this;
        AbstractContainerMenu handler = acc.getHandler();

        if (modelBrowserWidget.handleClick(click, doubled, handler, name, this)) {
            // ModelBrowser.LOGGER.info("Handled mouse click in model browser");
            return true;
        }

        return super.mouseClicked(click, doubled);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent click) {
        if (modelBrowserWidget == null || !modelBrowserWidget.isOpen())
            return super.mouseReleased(click);

        if (modelBrowserWidget.handleRelease(click)) {
            return true;
        }

        return super.mouseReleased(click);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor ctx) {
        if (modelBrowserWidget != null && modelBrowserWidget.isOpen())
            modelBrowserWidget.extractRenderState(ctx);
        super.extractRenderState(ctx);
    }
}
