package GL_Java.GM_Skeletons;

import me.zed_0xff.zombie_buddy.Patch;

@Patch(className = "zombie.network.packets.character.ZombieSynchronizationPacket", methodName = "parse")
public final class GM_Skeletons_Report_Patch {
    private GM_Skeletons_Report_Patch() {
    }

    @Patch.OnExit
    public static void GM_Exit() {
        GM_Skeletons.GM_Report();
    }
}
