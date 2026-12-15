package com.ctnh.ctnhastral.registry;

import com.ctnh.ctnhastral.client.gui.screen.RocketFuelScreen;
import com.ctnh.ctnhastral.common.menu.RocketFuelMenu;
import com.tterrag.registrate.util.entry.MenuEntry;

import static com.ctnh.ctnhastral.CTNHAstral.REGISTRATE;

public class CAMenus {

    public static final MenuEntry<RocketFuelMenu> ROCKET_FUEL = REGISTRATE
            .menu("rocket_fuel", RocketFuelMenu::new, () -> RocketFuelScreen::new)
            .register();

    public static void init() {}

    private CAMenus() {}
}
