package net.usbwire.schedulertest;

import ca.spottedleaf.moonrise.common.util.EntityUtil;
import com.destroystokyo.paper.event.entity.EntityAddToWorldEvent;
import com.destroystokyo.paper.event.entity.EntityRemoveFromWorldEvent;
import io.papermc.paper.threadedregions.scheduler.ScheduledTask;
import java.util.function.Consumer;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.logger.slf4j.ComponentLogger;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.WorldCreator;
import org.bukkit.WorldType;
import org.bukkit.craftbukkit.entity.CraftEntity;
import org.bukkit.entity.Chicken;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityRemoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.world.ChunkUnloadEvent;
import org.bukkit.event.world.EntitiesUnloadEvent;
import org.bukkit.event.world.WorldLoadEvent;
import org.bukkit.event.world.WorldSaveEvent;
import org.bukkit.event.world.WorldUnloadEvent;
import org.bukkit.plugin.java.JavaPlugin;

public final class SchedulerTest extends JavaPlugin implements Listener {
	private static SchedulerTest INSTANCE;
	public final ComponentLogger mLogger;
	public final NamespacedKey test1 = NamespacedKey.fromString("test1", this);

	public SchedulerTest() {
		INSTANCE = this;
		this.mLogger = this.getComponentLogger();

	}

	public static SchedulerTest getInstance() {
		if (INSTANCE == null) {
			return null;
		}
		return INSTANCE;
	}

	@Override
	public void onEnable() {
		Bukkit.getPluginManager().registerEvents(this, this);
		Bukkit.getScheduler().runTask(this, (task) -> {
			final var wc = WorldCreator.ofKey(test1);
			wc.type(WorldType.FLAT);
			wc.generatorSettings("""
				{"biome":"minecraft:plains","layers":[{"block":"minecraft:air","height":1}]}
			""");
			final var world = wc.createWorld();
			spawnTestDummy(world);
		});
	}

	@EventHandler
	public void disconnect(PlayerQuitEvent event) {
		final var world = event.getPlayer().getWorld();
		if (world.getKey().equals(test1)) {
			Bukkit.getScheduler().runTaskLater(this, task -> {
				final var test1World = Bukkit.getWorld(test1);
				test1World.removePluginChunkTickets(this);
				if (test1World != null) {
					Bukkit.unloadWorld(test1World, true);
				}
			}, 1L);
		}
	}

	@EventHandler
	public void world(WorldLoadEvent event) {
		final var world = event.getWorld();
		if (world.getKey().equals(test1)) {
			Bukkit.getScheduler().runTaskLater(this, task -> {
				mLogger.info("unloading test1 world");
				final var test1World = Bukkit.getWorld(test1);
				test1World.removePluginChunkTickets(this);
				if (test1World != null) {
					Bukkit.unloadWorld(test1World, true);
				}
			}, 600L);
		}
	}

	public void spawnTestDummy(World world) {
		final var loc = new Location(null, 0, 1, 0);
		world.getChunkAtAsync(loc, true, (chunk) -> {
			chunk.addPluginChunkTicket(this);
			world.getBlockAt(loc).setType(Material.BEDROCK);
			final var entityLoc = loc.clone().add(0, 1, 0);
			world.getBlockAt(entityLoc).setType(Material.AIR);
			world.spawn(entityLoc, Chicken.class, chicken -> {
				chicken.customName(Component.text("test1", NamedTextColor.RED));
			});
		});
	}

	@EventHandler
	public void addEntity(EntityAddToWorldEvent event) {
		if (!(event.getEntity() instanceof Chicken chicken)) {
			return;
		}
		final var consumer = new Consumer<ScheduledTask>() {
			final Component name = chicken.customName();
			int mT = 0;
			@Override
			public void accept(ScheduledTask task) {
				// the do nothing inator
				mT++;
			}
			public void cancel() {
				if (name == null) {
					return;
				}
				mLogger.info(name.append(Component.text(mT)));
			}
		};
		chicken.getScheduler().runAtFixedRate(this, consumer, consumer::cancel, 1, 1);
	}

	@EventHandler
	public void unloadWorld(WorldUnloadEvent event) {
		this.mLogger.info("WorldUnloadEvent");
	}

	@EventHandler
	public void unloadChunk(ChunkUnloadEvent event) {
		this.mLogger.info("ChunkUnloadEvent");
	}

	@EventHandler
	public void removeEntity2(EntityRemoveEvent event) {
		this.mLogger.info("EntityRemoveEvent");
	}

	public void removeEntity3(EntityRemoveFromWorldEvent event) {
		this.mLogger.info("EntityRemoveFromWorldEvent");
	}

	@EventHandler
	public void saveWorld(WorldSaveEvent event) {
		this.mLogger.info("WorldSaveEvent");
	}

	@EventHandler
	public void removeEntity(EntitiesUnloadEvent event) {
		this.mLogger.info("EntitiesUnloadEvent");
		final var entities = event.getEntities();
		for (var entity : entities) {
			if (entity.customName() == null) {
				return;
			}
			// nms cause
			final var craftEntity = ((CraftEntity) entity);
			final var nmsEntity = craftEntity.getHandle();
			final var nmsCause = ((CraftEntity) entity).getRemovalReason();
			this.mLogger.info(entity.customName()
				.appendSpace()
				.append(Component.text("" + nmsCause))
				.appendNewline()
				.append(Component.text(EntityUtil.dumpEntity(nmsEntity)))
			);
		}
	}

	@Override
	public void onDisable() {
		// Plugin shutdown logic
	}
}
