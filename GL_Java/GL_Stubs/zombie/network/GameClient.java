package zombie.network;

import java.util.List;

import zombie.characters.IsoPlayer;
import zombie.core.raknet.UdpConnection;
import zombie.core.utils.UpdateLimit;

public final class GameClient {
    public static final GameClient instance = null;
    public static boolean client;
    public static UdpConnection connection;
    public final UpdateLimit sendZombieTimer = null;

    public List<IsoPlayer> getPlayers() {
        return null;
    }
}
