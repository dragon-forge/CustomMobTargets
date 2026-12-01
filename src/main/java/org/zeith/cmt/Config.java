package org.zeith.cmt;

import com.google.common.base.Stopwatch;
import com.google.gson.*;
import lombok.extern.slf4j.Slf4j;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import org.zeith.hammerlib.util.mcf.Resources;

import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.function.BiPredicate;

@Slf4j(topic = "CustomMobTargets.Config")
public class Config
{
	static final Map<ResourceLocation, AttackEntity> ENTITY_MAP = new HashMap<>();
	
	static File dst;
	
	static void setup(File dstDir)
	{
		dst = dstDir;
		reload();
	}
	
	public static AttackEntity get(ResourceLocation id)
	{
		return ENTITY_MAP.get(id);
	}
	
	public static void reload()
	{
		if(dst == null) return;
		
		Stopwatch sw = Stopwatch.createStarted();
		
		if(!dst.isDirectory())
		{
			if(dst.mkdirs()) __template();
			else return;
		}
		
		ENTITY_MAP.clear();
		
		for(File file : getAllJsons())
		{
			try(FileReader r = new FileReader(file))
			{
				JsonObject root = GsonHelper.parse(r);
				AttackEntity ent = new AttackEntity(root);
				ENTITY_MAP.put(Resources.location(ent.entity), ent);
			} catch(IOException e)
			{
				log.error("Failed to parse config file {}", file.getName(), e);
			}
		}
		
		log.info("Mob target reload complete in {}. Loaded {} entries.", sw.stop(), ENTITY_MAP.size());
	}
	
	static File[] getAllJsons()
	{
		return dst.listFiles(f -> !f.getName().startsWith("__") && f.getName().toLowerCase(Locale.ROOT).endsWith(".json"));
	}
	
	static void __template()
	{
		File file = new File(dst, "__creeper.json");
		try
		{
			Files.writeString(file.toPath(), "{\n" +
							"  \"entity\": \"minecraft:creeper\",\n" +
							"  \"targets\": [\n" +
							"    {\n" +
							"\t  \"priority\": 2,\n" +
							"\t  \"check_sight\": true,\n" +
							"\t  \"entity\": \"minecraft:sheep\"\n" +
							"    }\n" +
							"  ]\n" +
							"}",
					StandardOpenOption.CREATE
			);
		} catch(IOException | ClassCastException | IllegalStateException | UnsupportedOperationException e)
		{
			log.error("Failed to create template file {}", file.getName(), e);
		}
		
		file = new File(dst, "__README.txt");
		try
		{
			Files.writeString(file.toPath(), "This folder is searched for JSON files that do not start with a double underscore.\n" +
					"All JSON files must have an \"entity\" string key (mod:entity) and a \"targets\" JSON array.\n" +
					"The \"targets\" array contains a list of JSON objects, for each entity target.\n" +
					"Each entity target object must have an \"entity\" string key (mod:entity), optionally integer \"priority\" and boolean \"check_sight\" entries may be added.\n" +
					"\"priority\" responds to how important the AI task for attacking is.\n" +
					"\"check_sight\" responds for the sight checking, in other words, should the entity target another entity if there is no direct sight.\n" +
					"\n" +
					"One extra note is the \"/cmt\" command\n" +
					"You can reload configs by running \"/cmt reload\"", StandardOpenOption.CREATE
			);
		} catch(IOException e)
		{
			log.error("Failed to create readme file {}", file.getName(), e);
		}
	}
	
	public static class AttackEntity
	{
		public final String entity;
		public final List<AttackTarget> targets;
		
		public AttackEntity(String entity, List<AttackTarget> targets)
		{
			this.entity = entity;
			this.targets = Collections.unmodifiableList(new ArrayList<>(targets));
		}
		
		public AttackEntity(JsonObject root)
		{
			this.entity = root.get("entity").getAsString();
			List<AttackTarget> targets = new ArrayList<>();
			JsonArray targetsJSON = root.getAsJsonArray("targets");
			for(JsonElement element : targetsJSON) targets.add(new AttackTarget(element.getAsJsonObject()));
			this.targets = Collections.unmodifiableList(targets);
		}
	}
	
	public static class AttackTarget
	{
		public final int priority;
		public final boolean check_sight;
		public final String entity;
		public final BiPredicate<Level, EntityType<?>> checker;
		
		public AttackTarget(JsonObject root)
		{
			this.priority = root.get("priority").getAsInt();
			this.check_sight = root.get("check_sight").getAsBoolean();
			this.entity = root.get("entity").getAsString();
			
			var loc = Resources.location(this.entity);
			
			if(this.entity.startsWith("#"))
			{
				TagKey<EntityType<?>> typeTag = TagKey.create(Registries.ENTITY_TYPE, loc);
				this.checker = (__, type) -> type.is(typeTag);
			} else
			{
				this.checker = (level, type) -> loc.equals(level.registryAccess().registryOrThrow(Registries.ENTITY_TYPE).getKeyOrNull(type));
			}
		}
	}
}