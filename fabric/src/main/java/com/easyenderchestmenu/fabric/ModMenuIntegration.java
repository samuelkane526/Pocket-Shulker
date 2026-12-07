package com.easyenderchestmenu.fabric;

import com.easyenderchestmenu.common.client.PocketShulkerConfigScreen;
import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;

/**
 * Exposes Pocket Shulker's configuration screen to Mod Menu when installed.
 */
public final class ModMenuIntegration implements ModMenuApi {
	@Override
	public ConfigScreenFactory<?> getModConfigScreenFactory() {
		return PocketShulkerConfigScreen::new;
	}
}
