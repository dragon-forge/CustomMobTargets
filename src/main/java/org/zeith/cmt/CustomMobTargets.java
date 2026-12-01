package org.zeith.cmt;

import com.mojang.brigadier.Command;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.server.ServerStartingEvent;
import org.zeith.hammerlib.core.adapter.LanguageAdapter;
import org.zeith.hammerlib.util.java.Cast;

@Mod(CustomMobTargets.MOD_ID)
public class CustomMobTargets
{
	public static final String MOD_ID = "cmt";
	
	public CustomMobTargets(IEventBus modBus)
	{
		GradleBuild.construct(getClass());
		modBus.addListener(GradleBuild::fingerprint);
		modBus.addListener(this::commonSetup);
		LanguageAdapter.registerMod(MOD_ID);
		NeoForge.EVENT_BUS.addListener(this::registerCommands);
		NeoForge.EVENT_BUS.addListener(this::serverStarting);
	}
	
	private void commonSetup(FMLCommonSetupEvent e)
	{
		e.enqueueWork(() ->
		{
			Config.setup(FMLPaths.CONFIGDIR.get().resolve("CustomMobTargets").toFile());
		});
	}
	
	private void serverStarting(ServerStartingEvent e)
	{
		Config.reload();
	}
	
	private void registerCommands(RegisterCommandsEvent e)
	{
		e.getDispatcher().register(Commands
				.literal("cmt")
				.requires(css -> css.hasPermission(2))
				.then(Commands
						.literal("reload")
						.executes(context ->
						{
							Config.reload();
							context.getSource().sendSuccess(Cast.constant(Component.translatable("command.cmt.reload.ok")), true);
							return Command.SINGLE_SUCCESS;
						})
				)
		);
	}
}