package com.clutch.client;

import com.clutch.ChallengeRegistry;
import com.clutch.ClutchChallenge;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Controls on the first rows, then a paged list: click a challenge to practise it. */
public class ClutchScreen extends Screen {
    private static final int PER_PAGE = 12;
    private final int page;

    public ClutchScreen(int page) {
        super(Component.literal("Clutch Trainer"));
        this.page = page;
    }

    @Override
    protected void init() {
        String[][] controls = {
            {"On / Off", "toggle"}, {"Random", "random"}, {"Endless", "endless"}, {"Stats", "stats"},
            {"Skip", "skip"}, {"Restart", "restart"}, {"Pause", "pause"}, {"Enable all", "enable all"},
            {"Easy", "difficulty easy"}, {"Normal", "difficulty normal"}, {"Hard", "difficulty hard"}, {"Insane", "difficulty insane"}};
        int left = width / 2 - 160;
        for (int i = 0; i < controls.length; i++) {
            String command = controls[i][1];
            button(controls[i][0], left + (i % 4) * 80, 10 + (i / 4) * 22, 78, () -> run(command));
        }
        List<ClutchChallenge> all = new ArrayList<>(ChallengeRegistry.ALL.values());
        for (int i = 0; i < PER_PAGE && page * PER_PAGE + i < all.size(); i++) {
            ClutchChallenge c = all.get(page * PER_PAGE + i);
            button(c.name(), left + (i % 2) * 160, 82 + (i / 2) * 22, 158, () -> run("practice " + c.id()));
        }
        int pages = (all.size() + PER_PAGE - 1) / PER_PAGE;
        button("< Page", left, 218, 78, () -> minecraft.setScreen(new ClutchScreen((page + pages - 1) % pages)));
        button("Page >", left + 242, 218, 78, () -> minecraft.setScreen(new ClutchScreen((page + 1) % pages)));
    }

    private void button(String label, int x, int y, int w, Runnable action) {
        addRenderableWidget(Button.builder(Component.literal(label), b -> action.run()).bounds(x, y, w, 20).build());
    }

    private void run(String command) {
        minecraft.player.connection.sendCommand("clutch " + command);
        onClose();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
