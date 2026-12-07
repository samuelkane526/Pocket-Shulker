package com.easyenderchestmenu.common;

import com.easyenderchestmenu.common.client.PocketShulkerConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Loader-independent mod constants and shared initialization helpers.
 * Intentionally free of any Fabric Loader or Fabric API imports.
 */
public final class EasyEnderchestMenuCommon {
	public static final String MOD_ID = "pocket-shulker";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	private EasyEnderchestMenuCommon() {
	}

	public static void init() {
		LOGGER.info("Initializing EasyEnderchestMenu (single-player client mode)");
		PocketShulkerConfig.load();
	}
}
