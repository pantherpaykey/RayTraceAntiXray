package integration;

import com.github.retrooper.packetevents.PacketEvents;
import com.github.retrooper.packetevents.event.*;
import com.github.retrooper.packetevents.protocol.packettype.PacketType;
import com.github.retrooper.packetevents.protocol.world.states.type.StateTypes;
import com.github.retrooper.packetevents.wrapper.play.server.*;
import java.nio.file.*;
import java.util.concurrent.atomic.AtomicBoolean;
import org.bukkit.*;
import org.bukkit.entity.Player;
import org.bukkit.event.*;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.plugin.java.JavaPlugin;

/** Test-only plugin for a disposable flat world and one loopback protocol client. */
public final class OreVisibility extends JavaPlugin implements Listener {
    private final AtomicBoolean masked = new AtomicBoolean();
    private final AtomicBoolean visible = new AtomicBoolean();
    private final AtomicBoolean hiddenAgain = new AtomicBoolean();
    private volatile int phase;
    private World world;
    private int section;
    private long started;

    @Override public void onEnable() {
        if (!"127.0.0.1".equals(getServer().getIp()) || getServer().getOnlineMode()) {
            throw new IllegalStateException("Integration tests require a private, offline-mode loopback server");
        }
        try {
            var report = Class.forName("net.minecraft.data.info.PacketReport");
            var encode = report.getDeclaredMethod("serializePackets");
            encode.setAccessible(true);
            var doc = (com.google.gson.JsonObject)encode.invoke(report.getConstructors()[0].newInstance(new Object[]{null}));
            var ack=Class.forName("net.minecraft.network.protocol.game.ServerboundAcceptTeleportationPacket");
            doc.addProperty("teleport_ack_has_position", java.util.Arrays.stream(ack.getConstructors()).anyMatch(c->c.getParameterCount()==6));
            Files.writeString(Path.of("packet-ids.json"), doc.toString());
        } catch (ReflectiveOperationException | java.io.IOException e) { throw new IllegalStateException(e); }
        world = getServer().getWorlds().getFirst();
        section = (32 - world.getMinHeight()) / 16;
        // Put both viewpoints and a single air-exposed ore in the same chunk.
        // Moving the observer must reveal the ore without resending the chunk.
        for (int x=1;x<16;x++) for (int z=1;z<16;z++) for (int y=30;y<=36;y++) {
            boolean wall = x==7 || y==30;
            world.getBlockAt(x,y,z).setType(wall ? Material.STONE : Material.AIR,false);
        }
        world.getBlockAt(10,32,8).setType(Material.DIAMOND_ORE,false);
        world.setSpawnLocation(view(4));
        getServer().getPluginManager().registerEvents(this,this);
        PacketEvents.getAPI().getEventManager().registerListener(new PacketListenerAbstract(PacketListenerPriority.MONITOR) {
            @Override public void onPacketSend(PacketSendEvent event) {
                if (event.getPacketType() == PacketType.Play.Server.CHUNK_DATA) {
                    var column = new WrapperPlayServerChunkData(event).getColumn();
                    if (column.getX()==0 && column.getZ()==0 && phase==0) {
                        var block = column.getChunks()[section].get(event.getUser().getClientVersion(),10,0,8);
                        if(block.getType()==StateTypes.STONE) masked.set(true);
                    }
                } else if (event.getPacketType() == PacketType.Play.Server.BLOCK_CHANGE) {
                    var change = new WrapperPlayServerBlockChange(event);
                    var pos = change.getBlockPosition();
                    if(pos.getX()==10 && pos.getY()==32 && pos.getZ()==8) {
                        var type=change.getBlockState().getType();
                        if((phase==1 || phase==3) && type==StateTypes.DIAMOND_ORE)visible.set(true);
                        if((phase==2 || phase==4) && type==StateTypes.STONE)hiddenAgain.set(true);
                    }
                }
            }
        });
        started=System.nanoTime();
        getServer().getScheduler().runTaskTimer(this,this::tick,10,5);
        getLogger().info("READY");
    }

    private Location view(int x){ return new Location(world,x+.5,31,8.5,-90,0); }
    @EventHandler public void join(PlayerJoinEvent e){ e.getPlayer().teleport(view(4)); }

    private void wall(Material material) {
        for (int y=31; y<=36; y++) {
            for (int z=1; z<16; z++) world.getBlockAt(7,y,z).setType(material, false);
        }
    }

    private void tick(){
        Player player=Bukkit.getPlayerExact("OreObserver");
        if(player!=null){
            if(phase==0 && masked.get()){phase=1;player.teleport(view(8));}
            else if(phase==1 && visible.get()){phase=2;player.teleport(view(4));}
            else if(phase==2 && hiddenAgain.get()){
                visible.set(false);
                phase=3;
                wall(Material.AIR);
            } else if(phase==3 && visible.get()){
                hiddenAgain.set(false);
                phase=4;
                wall(Material.STONE);
            } else if(phase==4 && hiddenAgain.get()){
                if(world.getBlockAt(10,32,8).getType()!=Material.DIAMOND_ORE)throw new IllegalStateException("World ore changed");
                phase=5;
                getLogger().info("PASS: initial mask, reveal and rehide after movement and wall edits, original ore intact");
                Bukkit.shutdown();
                return;
            }
        }
        if((System.nanoTime()-started)>90_000_000_000L){
            getLogger().severe("FAIL: player="+(player!=null)+" masked="+masked+" revealed="+visible+" hiddenAgain="+hiddenAgain);
            Bukkit.shutdown();
        }
    }
}
