package it.watcher;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class WatchScreen extends Screen {
	private EditBox field;

	public WatchScreen() {
		super(Component.literal("Giocatore da avvisare"));
	}

	@Override
	protected void init() {
		field = new EditBox(this.font, this.width / 2 - 100, this.height / 2 - 10, 200, 20, Component.literal("Nome"));
		field.setMaxLength(16);
		field.setValue(WatcherMod.getTarget());
		addRenderableWidget(field);
		setInitialFocus(field);

		addRenderableWidget(Button.builder(Component.literal("Salva"), b -> save())
				.bounds(this.width / 2 - 100, this.height / 2 + 20, 98, 20).build());
		addRenderableWidget(Button.builder(Component.literal("Annulla"), b -> onClose())
				.bounds(this.width / 2 + 2, this.height / 2 + 20, 98, 20).build());
	}

	private void save() {
		WatcherMod.setTarget(field.getValue());
		onClose();
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
		super.extractRenderState(graphics, mouseX, mouseY, partialTick);
		String label = "Nome del giocatore da avvisare";
		graphics.text(this.font, label, this.width / 2 - this.font.width(label) / 2, this.height / 2 - 28, 0xFFFFFFFF, true);
	}
}
