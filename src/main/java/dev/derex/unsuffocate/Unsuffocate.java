package dev.derex.unsuffocate;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

public class Unsuffocate extends JavaPlugin implements TabCompleter {

    @Override
    public void onEnable() {
        if (getCommand("unsuffocate") != null) {
            getCommand("unsuffocate").setTabCompleter(this);
        }
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("Run this command in-game.");
            return true;
        }

        int radius = 40;
        Location fixedTarget = null;

        try {
            if (args.length == 1) {
                if (isMeFlag(args[0])) fixedTarget = player.getLocation();
                else radius = Math.min(150, Math.max(1, Integer.parseInt(args[0])));
            } else if (args.length == 2) {
                radius = Math.min(150, Math.max(1, Integer.parseInt(args[0])));
                if (!isMeFlag(args[1])) {
                    player.sendMessage("§cUsage: /unsuffocate [radius] [me | <x> <y> <z>]");
                    return true;
                }
                fixedTarget = player.getLocation();
            } else if (args.length == 3) {
                fixedTarget = parseCoords(player.getWorld(), args[0], args[1], args[2]);
            } else if (args.length == 4) {
                radius = Math.min(150, Math.max(1, Integer.parseInt(args[0])));
                fixedTarget = parseCoords(player.getWorld(), args[1], args[2], args[3]);
            } else if (args.length > 4) {
                player.sendMessage("§cUsage: /unsuffocate [radius] [me | <x> <y> <z>]");
                return true;
            }
        } catch (NumberFormatException ex) {
            player.sendMessage("§cUsage: /unsuffocate [radius] [me | <x> <y> <z>]");
            return true;
        }

        int moved = 0;
        int stuck = 0;
        Map<Long, Boolean> safeCache = (fixedTarget == null) ? new HashMap<>(256) : null;

        for (Entity e : player.getNearbyEntities(radius, radius, radius)) {
            if (!(e instanceof LivingEntity le) || le instanceof Player || !isSuffocating(le)) continue;

            le.setNoDamageTicks(100);
            AttributeInstance maxHp = le.getAttribute(Attribute.GENERIC_MAX_HEALTH);
            if (maxHp != null) le.setHealth(maxHp.getValue());

            if (fixedTarget != null) {
                Location dest = fixedTarget.clone();
                dest.setYaw(le.getLocation().getYaw());
                dest.setPitch(le.getLocation().getPitch());
                le.teleportAsync(dest);
                moved++;
            } else if (rescueToNearestSafe(le, 8, safeCache)) {
                moved++;
            } else {
                stuck++;
            }
        }

        String destLabel = (fixedTarget == null)
                ? "nearest safe spots"
                : String.format(Locale.ROOT, "(%.1f, %.1f, %.1f)", fixedTarget.getX(), fixedTarget.getY(), fixedTarget.getZ());

        player.sendMessage("§a[Unsuffocate] Moved " + moved + " suffocating mob(s) to " + destLabel + " (radius " + radius + ").");
        if (stuck > 0) {
            player.sendMessage("§e[Unsuffocate] " + stuck + " mob(s) had no safe spot within 8 blocks — run §f/unsuffocate " + radius + " me§e.");
        }
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (!(sender instanceof Player p)) return List.of();
        Location loc = p.getLocation();
        String x = String.valueOf(loc.getBlockX());
        String y = String.valueOf(loc.getBlockY());
        String z = String.valueOf(loc.getBlockZ());

        return switch (args.length) {
            case 1 -> List.of("25", "40", "75", "me", x);
            case 2 -> List.of("me", x, y);
            case 3 -> List.of(y, z);
            case 4 -> List.of(z);
            default -> List.of();
        };
    }

    private static boolean isMeFlag(String s) {
        String low = s.toLowerCase(Locale.ROOT);
        return low.equals("me") || low.equals("--me") || low.equals("-m");
    }

    private static Location parseCoords(World world, String sx, String sy, String sz) {
        double x = Double.parseDouble(sx);
        double y = Double.parseDouble(sy);
        double z = Double.parseDouble(sz);
        if (!sx.contains(".")) x += 0.5;
        if (!sz.contains(".")) z += 0.5;
        return new Location(world, x, y, z);
    }

    private boolean rescueToNearestSafe(LivingEntity entity, int maxRadius, Map<Long, Boolean> safeCache) {
        Location origin = entity.getLocation();
        World world = origin.getWorld();
        if (world == null) return false;

        int ox = origin.getBlockX();
        int oy = origin.getBlockY();
        int oz = origin.getBlockZ();
        int minY = world.getMinHeight() + 1;
        int maxY = world.getMaxHeight() - 2;

        for (int dy = 1; dy <= maxRadius; dy++) {
            int y = oy + dy;
            if (y <= maxY && isSafeSpot(world, ox, y, oz, safeCache)) {
                entity.teleportAsync(new Location(world, ox + 0.5, y, oz + 0.5, origin.getYaw(), origin.getPitch()));
                return true;
            }
        }

        for (int r = 1; r <= maxRadius; r++) {
            for (int dy = 0; dy <= maxRadius; dy++) {
                int[] yOffsets = (dy == 0) ? new int[]{0} : new int[]{dy, -dy};
                for (int yOff : yOffsets) {
                    int y = oy + yOff;
                    if (y < minY || y > maxY) continue;
                    for (int dx = -r; dx <= r; dx++) {
                        for (int dz = -r; dz <= r; dz++) {
                            if (Math.max(Math.abs(dx), Math.abs(dz)) != r) continue;
                            if (isSafeSpot(world, ox + dx, y, oz + dz, safeCache)) {
                                entity.teleportAsync(new Location(world, ox + dx + 0.5, y, oz + dz + 0.5, origin.getYaw(), origin.getPitch()));
                                return true;
                            }
                        }
                    }
                }
            }
        }
        return false;
    }

    private boolean isSafeSpot(World world, int x, int y, int z, Map<Long, Boolean> cache) {
        long key = (((long) x & 0x3FFFFFFL) << 38) | (((long) z & 0x3FFFFFFL) << 12) | ((long) y & 0xFFFL);
        Boolean cached = cache.get(key);
        if (cached != null) return cached;

        boolean safe = world.getType(x, y - 1, z).isSolid()
                && isOpenAir(world.getType(x, y, z))
                && isOpenAir(world.getType(x, y + 1, z));
        cache.put(key, safe);
        return safe;
    }

    private static boolean isSuffocating(LivingEntity entity) {
        Location eye = entity.getEyeLocation();
        World world = eye.getWorld();
        return world != null && world.getType(eye.getBlockX(), eye.getBlockY(), eye.getBlockZ()).isOccluding();
    }

    private static boolean isOpenAir(Material mat) {
        return mat.isAir() || (!mat.isSolid() && mat != Material.WATER && mat != Material.LAVA && mat != Material.POWDER_SNOW && mat != Material.FIRE && mat != Material.SOUL_FIRE);
    }
}
